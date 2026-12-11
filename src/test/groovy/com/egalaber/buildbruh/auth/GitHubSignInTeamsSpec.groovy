package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockGitHub.AVATAR_URL
import static com.egalaber.buildbruh.auth.MockGitHub.organisation

import com.egalaber.buildbruh.auth.service.MembershipService
import com.egalaber.buildbruh.auth.service.UserService
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.concurrent.CompletableFuture
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/**
 * The Teams and memberships a GitHub sign-in creates itself, so the first /api/v1 requests of the session find them,
 * against the mock GitHub: the user is octocat (id 1), whose Solo-Team is the Team (github, 1), the mock lists the
 * organisation acme-corp. It relies on the empty state of BaseGitHubSignInSpec: no team_member, team or app_user row
 * exists before a test.
 */
class GitHubSignInTeamsSpec extends BaseGitHubSignInSpec {

    @Autowired
    JdbcTemplate jdbc

    @Autowired
    MembershipService memberships

    @Autowired
    UserService users

    // TC1
    def "Signing in creates the Solo-Team and the listed organisation's Team and the user's membership of both, before any /api/v1 call"() {
        given:
        MockGitHub.organisationsAre([organisation('acme-corp', 10L, null)])

        when:
        HttpResponse<String> response = signIn()

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/home')

        and: 'both Teams exist, though no /api/v1 request was made'
        jdbc.queryForList("select login from team where provider = 'github' order by login", String) == ['acme-corp', 'octocat']

        and: 'the user is a member of both'
        jdbc.queryForList('''
                select t.login
                from team_member m
                join team t on t.id = m.team_id
                join app_user u on u.id = m.user_id
                where u.provider = 'github' and u.login = 'octocat'
                order by t.login
                ''', String) == ['acme-corp', 'octocat']
    }

    // TC3
    def "Four /api/v1 requests at once right after a fresh sign-in all answer 200"() {
        given:
        String cookie = signedInCookie()

        when:
        List<CompletableFuture<HttpResponse<String>>> requests = (1..4).collect {
            browser.sendAsync(
                    HttpRequest.newBuilder(URI.create(apiUrl('/api/v1/projects')))
                            .header('Cookie', cookie)
                            .header('X-Build-Bruh-Team', 'acme-corp')
                            .GET().build(),
                    HttpResponse.BodyHandlers.ofString())
        }
        List<Integer> statuses = requests.collect { it.get().statusCode() }

        then:
        statuses == [200, 200, 200, 200]
    }

    // TC4 (guard)
    def "A session whose organisation's Team was deleted still answers 200 and gets the Team and the membership again"() {
        given: 'a signed-in session, then the Team of acme-corp is gone, with its memberships'
        String cookie = signedInCookie()
        jdbc.update("delete from team_member where team_id in (select id from team where login = 'acme-corp')")
        jdbc.update("delete from team where login = 'acme-corp'")
        assert teamsNamed('acme-corp') == 0

        when:
        HttpResponse<String> response = browser.send(
                HttpRequest.newBuilder(URI.create(apiUrl('/api/v1/projects')))
                        .header('Cookie', cookie)
                        .header('X-Build-Bruh-Team', 'acme-corp')
                        .GET().build(),
                HttpResponse.BodyHandlers.ofString())

        then:
        response.statusCode() == 200
        teamsNamed('acme-corp') == 1
        jdbc.queryForList('''
                select u.login
                from team_member m
                join team t on t.id = m.team_id
                join app_user u on u.id = m.user_id
                where t.login = 'acme-corp'
                ''', String) == ['octocat']
    }

    // TC5 (guard: the memberships staying; the Solo-Team's join is new)
    def "Signing in when GitHub's organisations call fails keeps the existing memberships and joins only the Solo-Team anew"() {
        given: 'the user is a member of acme (10) and globex (20) from an earlier sign-in'
        MockGitHub.userIs(1, 'octocat', 'The Octocat', AVATAR_URL)
        def user = users.signedIn('github', '1', 'octocat', 'The Octocat', AVATAR_URL)
        memberships.join(user, 'github', '10', 'acme', null)
        memberships.join(user, 'github', '20', 'globex', null)
        MockGitHub.organisationsFailWith(500)

        when:
        HttpResponse<String> response = signIn()

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/home')

        and: 'the Solo-Team (1) is joined, the memberships of 10 and 20 stay, and no other Team exists'
        jdbc.queryForList("select provider_id from team where provider = 'github' order by provider_id::bigint", Long) == [1L, 10L, 20L]
        jdbc.queryForList('''
                select t.provider_id
                from team_member m
                join team t on t.id = m.team_id
                join app_user u on u.id = m.user_id
                where u.provider = 'github' and u.provider_user_id = '1'
                order by t.provider_id::bigint
                ''', Long) == [1L, 10L, 20L]
    }

    private int teamsNamed(String login) {
        jdbc.queryForObject('select count(*) from team where login = ?', Integer, login)
    }

    private HttpResponse<String> signIn() {
        Started started = startSignIn()
        callback(started, "code=abc&state=${started.state()}")
    }

    /** Signs in against the mock GitHub and returns the session cookie. */
    private String signedInCookie() {
        Started started = startSignIn()
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")
        assert response.statusCode() == 302
        // Signing in gives the session a new id: the browser keeps the cookie of the latest answer
        response.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first() ?: started.sessionCookie
    }
}
