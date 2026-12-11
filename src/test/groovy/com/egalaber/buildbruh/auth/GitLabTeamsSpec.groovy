package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockGitLab.AVATAR_URL
import static com.egalaber.buildbruh.auth.MockGitLab.NAMESPACE_ID
import static com.egalaber.buildbruh.auth.MockGitLab.USERNAME
import static com.egalaber.buildbruh.auth.MockGitLab.USER_ID
import static com.egalaber.buildbruh.auth.MockGitLab.group

import com.egalaber.buildbruh.auth.service.MembershipService
import com.egalaber.buildbruh.auth.service.UserService
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/**
 * The Teams of a GitLab user, against the mock GitLab: the Solo-Team is the user's personal namespace, the others
 * their top-level groups, read at sign-in; the user is tanuki (id 42), whose namespace has the id 500. It relies on
 * the empty state of BaseGitLabSignInSpec: no token, team_member, team or app_user row exists before a test.
 */
class GitLabTeamsSpec extends BaseGitLabSignInSpec {

    @Autowired
    JdbcTemplate jdbc

    @Autowired
    MembershipService memberships

    @Autowired
    UserService users

    // TC4
    def "The user's namespace is the Solo-Team, listed first with its Team id from the namespace, then the groups"() {
        given: 'namespace 500, groups acme (7) and beta (8)'
        MockGitLab.namespaceIs(USERNAME, 500L)
        MockGitLab.groupsAre([group('acme', 7L, 'https://gitlab.example/g/acme.png'), group('beta', 8L, null)])
        String cookie = signedInCookie()

        when:
        HttpResponse<String> response = send('GET', '/api/auth/user', cookie, null)

        then:
        response.statusCode() == 200
        List<Map> organisations = json(response).organisations as List<Map>
        organisations*.login == [USERNAME, 'acme', 'beta']
        organisations[1].avatarUrl == 'https://gitlab.example/g/acme.png'
        organisations[2].avatarUrl == null

        when: 'a token of the Solo-Team is created'
        HttpResponse<String> created = createToken(cookie, USERNAME)

        then: 'its Team is the namespace 500, not the user 42'
        created.statusCode() == 201
        gitLabTeamIds() == [7L, 8L, NAMESPACE_ID] // the user 42 is no Team
    }

    // TC5
    def "A user whose id equals a group's id has the Solo-Team and the group as two distinct Teams"() {
        given: 'the user has the id 7, the same as the group acme; her namespace is 500'
        MockGitLab.userIs(7L, USERNAME, 'Tanuki Fox', AVATAR_URL)
        String cookie = signedInCookie()

        when:
        HttpResponse<String> solo = createToken(cookie, USERNAME)
        HttpResponse<String> acme = createToken(cookie, 'acme')

        then:
        solo.statusCode() == 201
        acme.statusCode() == 201

        and: 'two Teams: the namespace 500 and the group 7'
        gitLabTeamIds() == [7L, 8L, NAMESPACE_ID]
        (json(solo).token as Map).id != (json(acme).token as Map).id
        memberOf() == [7L, 8L, NAMESPACE_ID]
    }

    // TC6
    def "Signing in when GitLab's groups call fails lists the Solo-Team only, keeps the memberships and signs in"() {
        given: 'the user is a member of her Solo-Team and of the group old'
        joinEarlier()
        MockGitLab.groupsFailWith(500)

        when:
        HttpResponse<String> response = signIn()

        then: 'the sign-in succeeds'
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/home')

        and: 'only the Solo-Team is listed'
        String cookie = response.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first()
        (json(send('GET', '/api/auth/user', cookie, null)).organisations as List<Map>)*.login == [USERNAME]

        and: 'no membership is removed'
        memberOf() == [9L, NAMESPACE_ID]
    }

    // TC7
    def "Signing in when GitLab lists only the group acme removes the membership of the left group old, not the Solo-Team's"() {
        given: 'the user is a member of her Solo-Team, of acme and of the group old'
        joinEarlier()
        memberships.join(users.signedIn('gitlab', String.valueOf(USER_ID), USERNAME, 'Tanuki Fox', AVATAR_URL), 'gitlab', '7', 'acme', null)
        MockGitLab.groupsAre([group('acme', 7L, null)])

        when:
        HttpResponse<String> response = signIn()

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/home')
        memberOf() == [7L, NAMESPACE_ID]
    }

    // TC8
    def "Signing in when GitLab's namespace call fails redirects to the failure address, without a session"() {
        given:
        MockGitLab.namespaceFailsWith(500)
        Started started = startSignIn()

        when:
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/login?error')
        send('GET', '/api/auth/user', started.sessionCookie, null).statusCode() == 401
    }

    // TC9
    def "A GitLab Team creates a Team token and calls /api/v1 with it"() {
        given:
        String cookie = signedInCookie()

        when: 'a token for the group acme is created'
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

    /** The user as an earlier sign-in left her: a member of the Solo-Team (namespace 500) and of the group old (9). */
    private void joinEarlier() {
        def user = users.signedIn('gitlab', String.valueOf(USER_ID), USERNAME, 'Tanuki Fox', AVATAR_URL)
        memberships.join(user, 'gitlab', String.valueOf(NAMESPACE_ID), USERNAME, AVATAR_URL)
        memberships.join(user, 'gitlab', '9', 'old', null)
    }

    /** The GitLab ids of the Teams that exist, sorted. */
    private List<Long> gitLabTeamIds() {
        jdbc.queryForList("select provider_id from team where provider = 'gitlab' order by provider_id::bigint", Long)
    }

    /** The GitLab ids of the Teams the user tanuki is a member of, sorted. */
    private List<Long> memberOf() {
        jdbc.queryForList('''
                select t.provider_id
                from team_member m
                join team t on t.id = m.team_id
                join app_user u on u.id = m.user_id
                where t.provider = 'gitlab' and u.provider = 'gitlab' and u.login = ?
                order by t.provider_id::bigint
                ''', Long, USERNAME)
    }
}
