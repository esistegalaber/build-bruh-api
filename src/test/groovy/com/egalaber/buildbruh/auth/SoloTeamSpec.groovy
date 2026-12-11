package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockGitHub.AVATAR_URL
import static com.egalaber.buildbruh.auth.MockGitHub.organisation

import com.egalaber.buildbruh.auth.service.MembershipService
import com.egalaber.buildbruh.auth.service.TokenService
import com.egalaber.buildbruh.auth.service.UserService
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/**
 * The Solo-Team: the signed-in user's own GitHub account is an organisation of theirs, listed first and usable like
 * any organisation, and only theirs. Against the mock GitHub: the user is octocat (id 1), the other one hubot
 * (id 2). It relies on the empty state of BaseGitHubSignInSpec: no token, team_member, team or app_user row exists
 * before a test.
 */
class SoloTeamSpec extends BaseGitHubSignInSpec {

    static final String TOKEN_PATH = '/api/auth/token'

    @Autowired
    TokenService tokens

    @Autowired
    MembershipService memberships

    @Autowired
    UserService users

    @Autowired
    JdbcTemplate jdbc

    // TC1
    def "The user's own account is listed first with their avatar URL, then their organisations sorted by login ignoring case"() {
        given:
        MockGitHub.organisationsAre([organisation('zeta-org', 'https://avatars.example/o/2'), organisation('Alpha', null)])

        when:
        HttpResponse<String> response = send('GET', '/api/auth/user', signIn(), null)

        then:
        response.statusCode() == 200
        json(response).organisations == [
                [login: 'octocat', avatarUrl: AVATAR_URL],
                [login: 'Alpha', avatarUrl: null],
                [login: 'zeta-org', avatarUrl: 'https://avatars.example/o/2']]
    }

    // TC2
    def "A user without organisations has the Solo-Team as their only organisation"() {
        given:
        MockGitHub.organisationsAre([])

        when:
        HttpResponse<String> response = send('GET', '/api/auth/user', signIn(), null)

        then:
        response.statusCode() == 200
        json(response).organisations == [[login: 'octocat', avatarUrl: AVATAR_URL]]
    }

    // TC3
    def "The Solo-Team is listed also when GitHub's organisations call #failure"() {
        given:
        stub()

        when:
        HttpResponse<String> response = send('GET', '/api/auth/user', signIn(), null)

        then:
        response.statusCode() == 200
        json(response).organisations == [[login: 'octocat', avatarUrl: AVATAR_URL]]

        where:
        failure                  | stub
        'answers 500'            | { MockGitHub.organisationsFailWith(500) }
        'drops the connection'   | { MockGitHub.organisationsDropTheConnection() }
    }

    // TC4
    def "Creating, listing and revoking a token of the Solo-Team works, and the user becomes its member"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> created = create(cookie, 'octocat')

        then:
        created.statusCode() == 201
        Map body = json(created)
        (body.token as Map).name == 'CI'
        (body.token as Map).createdBy == 'octocat'

        and: 'the Team (github, 1) exists, the secret is active for it and the user is a member'
        teamIds() == [1L, MockGitHub.organisation(MockGitHub.ORGANISATION_LOGIN, null).id as Long] // the Solo-Team and the listed organisation, both made at sign-in
        Long id = (body.token as Map).id as Long
        tokens.active(body.secret as String).get().id == id
        membersOfSoloTeam() == ['octocat']

        when:
        HttpResponse<String> listed = send('GET', "${TOKEN_PATH}?organisation=octocat", cookie, null)

        then:
        listed.statusCode() == 200
        jsonList(listed)*.id == [id]

        when:
        HttpResponse<String> revoked = send('DELETE', "${TOKEN_PATH}/${id}", cookie, null)

        then:
        revoked.statusCode() == 204
        tokens.active(body.secret as String).isEmpty()
        jsonList(send('GET', "${TOKEN_PATH}?organisation=octocat", cookie, null))*.revokedAt.every { it != null }
    }

    // TC5
    def "Signing in again when GitHub lists no organisation keeps the user a member of the Solo-Team"() {
        given:
        def user = users.signedIn('github', '1', 'octocat', 'The Octocat', AVATAR_URL)
        memberships.join(user, 'github', '1', 'octocat', AVATAR_URL)
        assert membersOfSoloTeam() == ['octocat']
        MockGitHub.organisationsAre([])

        when:
        signIn()

        then:
        membersOfSoloTeam() == ['octocat']
    }

    // TC6
    def "Another user can't create (403), list (403) or revoke (404) the tokens of octocat's Solo-Team"() {
        given:
        HttpResponse<String> created = create(signIn(), 'octocat')
        assert created.statusCode() == 201
        Map body = json(created)
        long id = (body.token as Map).id as Long
        MockGitHub.userIs(2, 'hubot', 'Hubot', AVATAR_URL)
        String cookieOfB = signIn()

        when:
        HttpResponse<String> creation = create(cookieOfB, 'octocat')
        HttpResponse<String> listing = send('GET', "${TOKEN_PATH}?organisation=octocat", cookieOfB, null)
        HttpResponse<String> revocation = send('DELETE', "${TOKEN_PATH}/${id}", cookieOfB, null)

        then:
        creation.statusCode() == 403
        listing.statusCode() == 403
        revocation.statusCode() == 404

        and: 'nothing changed: one token, still active, and hubot is no member'
        tokens.active(body.secret as String).isPresent()
        jdbc.queryForObject('select count(*) from token', Integer) == 1
        membersOfSoloTeam() == ['octocat']
    }

    /** Signs in against the mock GitHub as whoever it knows now, and returns the session cookie. */
    private String signIn() {
        Started started = startSignIn()
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")
        assert response.statusCode() == 302
        assert redirectedTo(response) == apiUrl('/home')
        // Signing in gives the session a new id: the browser keeps the cookie of the latest answer
        response.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first() ?: started.sessionCookie
    }

    private HttpResponse<String> create(String cookie, String organisation) {
        send('POST', TOKEN_PATH, cookie, JsonOutput.toJson([organisation: organisation, name: 'CI']))
    }

    private HttpResponse<String> send(String method, String path, String cookie, String requestBody) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(apiUrl(path)))
                .method(method, requestBody == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(requestBody))
                .header('Cookie', cookie)
        if (requestBody != null) {
            request.header('Content-Type', 'application/json')
        }
        browser.send(request.build(), HttpResponse.BodyHandlers.ofString())
    }

    private static Map json(HttpResponse<String> response) {
        new JsonSlurper().parseText(response.body()) as Map
    }

    private static List<Map> jsonList(HttpResponse<String> response) {
        new JsonSlurper().parseText(response.body()) as List<Map>
    }

    /** The GitHub ids of the Teams that exist: the Solo-Team of octocat has the id 1. */
    private List<Long> teamIds() {
        jdbc.queryForList("select provider_id from team where provider = 'github' order by provider_id::bigint", Long)
    }

    /** The logins of the users that are members of the Team (github, 1), sorted. */
    private List<String> membersOfSoloTeam() {
        jdbc.queryForList('''
                select u.login
                from team_member m
                join team t on t.id = m.team_id
                join app_user u on u.id = m.user_id
                where t.provider = 'github' and t.provider_id = '1'
                order by u.login
                ''', String)
    }
}
