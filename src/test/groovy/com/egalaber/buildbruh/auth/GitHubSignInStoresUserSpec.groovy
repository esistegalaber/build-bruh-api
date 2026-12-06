package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockGitHub.ACCESS_TOKEN
import static com.egalaber.buildbruh.auth.MockGitHub.AVATAR_URL
import static com.egalaber.buildbruh.auth.MockGitHub.CLIENT_SECRET

import ch.qos.logback.classic.Level
import java.net.http.HttpResponse
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.sql.DataSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/**
 * A successful GitHub sign-in leaves the user in app_user, against the mock GitHub. It relies on the empty state of
 * BaseGitHubSignInSpec: no app_user row exists before a test. The timestamps are read as epoch seconds, so the specs don't depend on the
 * column type.
 */
class GitHubSignInStoresUserSpec extends BaseGitHubSignInSpec {

    @Autowired
    JdbcTemplate jdbc
    @Autowired
    DataSource dataSource

    // TC1
    def "A first sign-in stores the GitHub user, created and signed in at the same moment"() {
        given:
        MockGitHub.userIs(1, 'octocat', 'The Octocat', AVATAR_URL)
        Instant before = Instant.now()

        when:
        HttpResponse<String> response = signIn()
        Instant after = Instant.now()

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/home')

        and:
        List<Map<String, Object>> rows = storedUsers()
        rows.size() == 1
        rows.first().provider == 'github'
        rows.first().provider_user_id == '1'
        rows.first().login == 'octocat'
        rows.first().name == 'The Octocat'
        rows.first().avatar_url == AVATAR_URL
        rows.first().created_epoch.compareTo(rows.first().last_epoch) == 0

        and:
        Instant createdAt = instant(rows.first().created_epoch)
        !createdAt.isBefore(before.truncatedTo(ChronoUnit.MILLIS))
        !createdAt.isAfter(after.plusMillis(1))
    }

    // TC2
    def "A later sign-in of the same GitHub user updates login, name and avatar and moves the last sign-in"() {
        given:
        MockGitHub.userIs(1, 'oldlogin', 'Old Name', 'https://avatars.example/old')
        signIn()
        jdbc.update("update app_user set created_at = created_at - interval '1 day', "
                + "last_sign_in_at = last_sign_in_at - interval '1 day'")
        Map<String, Object> first = storedUsers().first()
        MockGitHub.userIs(1, 'octocat', 'The New Octocat', AVATAR_URL)
        Instant before = Instant.now()

        when:
        HttpResponse<String> response = signIn()

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/home')

        and:
        List<Map<String, Object>> rows = storedUsers()
        rows.size() == 1
        rows.first().id == first.id
        rows.first().provider == 'github'
        rows.first().provider_user_id == '1'
        rows.first().login == 'octocat'
        rows.first().name == 'The New Octocat'
        rows.first().avatar_url == AVATAR_URL
        rows.first().created_epoch.compareTo(first.created_epoch) == 0
        rows.first().last_epoch > first.last_epoch
        !instant(rows.first().last_epoch).isBefore(before.truncatedTo(ChronoUnit.MILLIS))
    }

    // TC3
    def "A first sign-in of a GitHub user without a name succeeds and stores the name as null"() {
        given:
        MockGitHub.userIs(1, 'octocat', null, AVATAR_URL)

        when:
        HttpResponse<String> response = signIn()

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/home')

        and:
        List<Map<String, Object>> rows = storedUsers()
        rows.size() == 1
        rows.first().login == 'octocat'
        rows.first().name == null
    }

    // TC4
    def "Two GitHub users are told apart by their id, not by their login"() {
        when: 'user 1 signs in, then user 2, who took over the login'
        MockGitHub.userIs(1, 'octocat', 'The Octocat', AVATAR_URL)
        HttpResponse<String> first = signIn()
        MockGitHub.userIs(2, 'octocat', 'Another Octocat', 'https://avatars.example/u/2')
        HttpResponse<String> second = signIn()

        then:
        redirectedTo(first) == apiUrl('/home')
        redirectedTo(second) == apiUrl('/home')

        and:
        List<Map<String, Object>> rows = storedUsers()
        rows.size() == 2
        rows*.provider_user_id == ['1', '2']
        rows*.name == ['The Octocat', 'Another Octocat']
    }

    // TC6
    def "A sign-in whose user can't be stored fails like any failed sign-in, without a row or secrets"() {
        given:
        ReadOnlyDatabase.on(dataSource)
        Started started = startSignIn()

        when:
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/login?error')

        and:
        log.authLines(Level.WARN).any { it.formattedMessage.contains('GitHub sign-in failed: user_not_stored') }
        log.authLines(Level.INFO).isEmpty()

        and:
        !log.everything().contains(ACCESS_TOKEN)
        !log.everything().contains(CLIENT_SECRET)

        and:
        storedUsers().isEmpty()

        cleanup:
        ReadOnlyDatabase.off(dataSource)
    }

    private HttpResponse<String> signIn() {
        Started started = startSignIn()
        callback(started, "code=abc&state=${started.state()}")
    }

    /** The stored users by id, with the timestamps as epoch seconds and the provider user id as text. */
    private List<Map<String, Object>> storedUsers() {
        jdbc.queryForList('''
                select id, provider, provider_user_id::text as provider_user_id, login, name, avatar_url,
                       extract(epoch from created_at) as created_epoch,
                       extract(epoch from last_sign_in_at) as last_epoch
                from app_user
                order by id
                ''')
    }

    private static Instant instant(BigDecimal epochSeconds) {
        Instant.EPOCH.plusNanos(epochSeconds.movePointRight(9).longValue())
    }
}
