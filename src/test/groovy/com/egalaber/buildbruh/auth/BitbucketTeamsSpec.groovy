package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockBitbucket.ACME_UUID
import static com.egalaber.buildbruh.auth.MockBitbucket.AVATAR_URL
import static com.egalaber.buildbruh.auth.MockBitbucket.BETA_UUID
import static com.egalaber.buildbruh.auth.MockBitbucket.DISPLAY_NAME
import static com.egalaber.buildbruh.auth.MockBitbucket.JO_UUID
import static com.egalaber.buildbruh.auth.MockBitbucket.NICKNAME
import static com.egalaber.buildbruh.auth.MockBitbucket.OLD_UUID
import static com.egalaber.buildbruh.auth.MockBitbucket.USER_UUID
import static com.egalaber.buildbruh.auth.MockBitbucket.workspace

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/**
 * The Teams of a Bitbucket user, against the mock Bitbucket: the Solo-Team is the user's personal workspace (else her
 * nickname), the others their workspaces, read at sign-in. It relies on the empty state of BaseBitbucketSignInSpec: no
 * token, team_member, team or app_user row exists before a test.
 */
class BitbucketTeamsSpec extends BaseBitbucketSignInSpec {

    @Autowired
    JdbcTemplate jdbc

    // TC4
    def "The personal workspace is the Solo-Team, listed first and not twice, then the other workspaces sorted ignoring case"() {
        given: 'the workspaces jo (personal), Beta and acme, in this order'
        MockBitbucket.workspacesAre([
                workspace('jo', JO_UUID, true, null),
                workspace('Beta', BETA_UUID, false, null),
                workspace('acme', ACME_UUID, false, 'https://bitbucket.example/workspaces/acme/avatar/')])
        String cookie = signedInCookie()

        when:
        HttpResponse<String> response = send('GET', '/api/auth/user', cookie, null)

        then:
        response.statusCode() == 200
        List<Map> organisations = json(response).organisations as List<Map>
        organisations*.login == ['jo', 'acme', 'Beta']
        organisations[1].avatarUrl == 'https://bitbucket.example/workspaces/acme/avatar/'
    }

    // TC5
    def "Without a personal workspace the nickname is the Solo-Team, and a workspace of the same slug ignoring case is left out and logged"() {
        given: 'the user has no personal workspace, her nickname is acme, and she is in the workspace ACME'
        Logger logger = (Logger) LoggerFactory.getLogger('com.egalaber')
        Level levelBefore = logger.level
        logger.level = Level.ALL
        MockBitbucket.userIs(USER_UUID, 'acme', DISPLAY_NAME, AVATAR_URL)
        MockBitbucket.workspacesAre([workspace('ACME', ACME_UUID, false, null)])

        when:
        String cookie = signedInCookie()
        HttpResponse<String> response = send('GET', '/api/auth/user', cookie, null)

        then: 'only the Solo-Team acme is listed, and it is the login'
        response.statusCode() == 200
        json(response).login == 'acme'
        (json(response).organisations as List<Map>)*.login == ['acme']

        and: 'one Team exists for her, not two'
        jdbc.queryForObject("select count(*) from team where provider = 'bitbucket'", Integer) == 1

        and: 'the workspace that was left out is in the log'
        log.everything().contains('ACME')

        cleanup:
        logger.level = levelBefore
    }

    // TC6
    def "Signing in when Bitbucket's workspaces call fails lists the Solo-Team only, keeps the memberships and signs in"() {
        given: 'an earlier sign-in made the user a member of the Team old'
        MockBitbucket.workspacesAre([workspace('old', OLD_UUID, false, null)])
        signedInCookie()
        MockBitbucket.workspacesFailWith(500)

        when:
        HttpResponse<String> response = signIn()

        then: 'the sign-in succeeds'
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/home')

        and: 'only the Solo-Team is listed, named by her nickname'
        String cookie = response.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first()
        (json(send('GET', '/api/auth/user', cookie, null)).organisations as List<Map>)*.login == [NICKNAME]

        and: 'no membership is removed'
        memberLogins() == [NICKNAME, 'old'].sort()
    }

    // TC7
    def "Signing in when Bitbucket lists only the workspace acme removes the membership of the left workspace old"() {
        given: 'an earlier sign-in made the user a member of the Teams old and acme'
        MockBitbucket.workspacesAre([workspace('old', OLD_UUID, false, null), workspace('acme', ACME_UUID, false, null)])
        signedInCookie()
        assert memberLogins() == [NICKNAME, 'acme', 'old'].sort()
        MockBitbucket.workspacesAre([workspace('acme', ACME_UUID, false, null)])

        when:
        HttpResponse<String> response = signIn()

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/home')
        memberLogins() == [NICKNAME, 'acme'].sort()
    }

    // TC8
    def "A Bitbucket Team creates a Team token and calls /api/v1 with it"() {
        given:
        String cookie = signedInCookie()

        when: 'a token for the workspace acme is created'
        HttpResponse<String> created = createToken(cookie, 'acme')

        then:
        created.statusCode() == 201
        String secret = json(created).secret

        when: 'it is used on /api/v1'
        HttpResponse<String> projects = browser.send(
                HttpRequest.newBuilder(URI.create(apiUrl('/api/v1/projects')))
                        .header('Authorization', 'Bearer ' + secret).GET().build(),
                HttpResponse.BodyHandlers.ofString())

        then:
        projects.statusCode() == 200
    }

    /** The logins of the Bitbucket Teams the user is a member of, sorted. */
    private List<String> memberLogins() {
        jdbc.queryForList('''
                select t.login
                from team_member m
                join team t on t.id = m.team_id
                join app_user u on u.id = m.user_id
                where t.provider = 'bitbucket' and u.provider = 'bitbucket'
                ''', String).sort()
    }
}
