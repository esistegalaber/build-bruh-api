package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockGitHub.AVATAR_URL
import static com.egalaber.buildbruh.auth.MockGitHub.organisation

import com.egalaber.buildbruh.auth.service.MembershipService
import com.egalaber.buildbruh.auth.service.UserService
import java.net.http.HttpResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/**
 * What a GitHub sign-in does to the user's Team memberships, against the mock GitHub: memberships of organisations
 * that GitHub no longer lists are dropped, unless GitHub's organisations call failed. It relies on the empty state
 * of BaseGitHubSignInSpec: no team_member, team or app_user row exists before a test.
 */
class GitHubSignInMembershipsSpec extends BaseGitHubSignInSpec {

    @Autowired
    MembershipService memberships

    @Autowired
    UserService users

    @Autowired
    JdbcTemplate jdbc

    def setup() {
        MockGitHub.userIs(1, 'octocat', 'The Octocat', AVATAR_URL)
        def user = users.signedIn('github', '1', 'octocat', 'The Octocat', AVATAR_URL)
        memberships.join(user, 'github', '10', 'acme', null)
        memberships.join(user, 'github', '20', 'globex', null)
    }

    // TC6
    def "Signing in when GitHub lists only organisation 10 leaves the user a member of 10 and of the Solo-Team only"() {
        given:
        MockGitHub.organisationsAre([organisation('acme', 10L, null)])

        when:
        HttpResponse<String> response = signIn()

        then:
        redirectedTo(response) == apiUrl('/home')
        memberOf() == [1L, 10L]
    }

    // TC7
    def "Signing in when GitHub's organisations call fails removes no membership, and joins the Solo-Team"() {
        given:
        MockGitHub.organisationsFailWith(500)

        when:
        HttpResponse<String> response = signIn()

        then:
        redirectedTo(response) == apiUrl('/home')
        memberOf() == [1L, 10L, 20L]
    }

    // TC8
    def "Signing in when GitHub lists no organisation leaves the user a member of the Solo-Team only"() {
        given:
        MockGitHub.organisationsAre([])

        when:
        HttpResponse<String> response = signIn()

        then:
        redirectedTo(response) == apiUrl('/home')
        memberOf() == [1L]
    }

    /** The GitHub organisation ids of the Teams the user octocat is a member of. */
    private List<Long> memberOf() {
        jdbc.queryForList('''
                select t.provider_id
                from team_member m
                join team t on t.id = m.team_id
                join app_user u on u.id = m.user_id
                where t.provider = 'github' and u.provider = 'github' and u.provider_user_id = '1'
                order by t.provider_id::bigint
                ''', Long)
    }

    private HttpResponse<String> signIn() {
        Started started = startSignIn()
        callback(started, "code=abc&state=${started.state()}")
    }
}
