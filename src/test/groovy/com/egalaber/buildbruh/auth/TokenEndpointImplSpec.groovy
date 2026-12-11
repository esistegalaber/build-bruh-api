package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockGitHub.AVATAR_URL
import static com.egalaber.buildbruh.auth.MockGitHub.organisation

import ch.qos.logback.classic.Level
import com.egalaber.buildbruh.auth.domain.Team
import com.egalaber.buildbruh.auth.domain.User
import com.egalaber.buildbruh.auth.service.CreatedToken
import com.egalaber.buildbruh.auth.service.TeamService
import com.egalaber.buildbruh.auth.service.TokenService
import com.egalaber.buildbruh.auth.service.UserService
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/**
 * POST, GET and DELETE /api/auth/token: signed-in members create, list and revoke their Team's tokens (the user
 * contract), against the mock GitHub, which lists the organisations acme (id 10) and beta (id 20) unless a feature
 * says otherwise. It relies on the empty state of BaseGitHubSignInSpec: no token, team_member, team or app_user row exists
 * before a test.
 */
class TokenEndpointImplSpec extends BaseGitHubSignInSpec {

    static final String TOKEN_PATH = '/api/auth/token'
    static final String JSON = 'application/json'

    @Autowired
    TokenService tokens

    @Autowired
    TeamService teams

    @Autowired
    UserService users

    @Autowired
    JdbcTemplate jdbc

    def setup() {
        MockGitHub.organisationsAre([organisation('acme', 10L, null), organisation('beta', 20L, null)])
    }

    // TC1
    def "Creating a token for acme answers 201 with the token and its secret, and the user joins the Team"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> response = create(cookie, [organisation: 'acme', name: 'CI'])

        then:
        response.statusCode() == 201
        Map body = json(response)
        body.keySet() == ['token', 'secret'] as Set
        Map token = body.token as Map
        token.name == 'CI'
        (token.prefix as String).length() == 8
        token.createdBy == 'octocat'
        token.containsKey('revokedAt')
        token.revokedAt == null
        token.id != null
        token.createdAt != null

        and:
        String secret = body.secret
        secret ==~ /bruh_[A-Za-z0-9_-]{43}/
        secret.startsWith('bruh_' + token.prefix)

        and: 'the secret is active, for the Team of organisation 10'
        Long activeId = tokens.active(secret).get().id
        activeId == (token.id as Long)
        providerIdOfTeamOfToken(activeId) == 10L

        and: 'the user is a member of that Team'
        membersOfOrganisation(10L) == ['octocat']
    }

    // TC2
    def "The organisation is matched ignoring case: ACME works like acme"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> response = create(cookie, [organisation: 'ACME', name: 'CI'])

        then:
        response.statusCode() == 201
        Map body = json(response)
        (body.secret as String) ==~ /bruh_[A-Za-z0-9_-]{43}/
        providerIdOfTeamOfToken(tokens.active(body.secret as String).get().id) == 10L
        countOf('team') == 3 // the Solo-Team, acme and beta, made at sign-in
        membersOfOrganisation(10L) == ['octocat']
    }

    // TC3
    def "Creating a token for an organisation that is not in the session answers 403 and creates no further Team and no token"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> response = create(cookie, [organisation: 'zeta', name: 'CI'])

        then:
        response.statusCode() == 403
        isExceptionInfo(json(response))
        countOf('team') == 3 // the Solo-Team, acme and beta, made at sign-in; zeta is none
        countOf('token') == 0
    }

    // TC4
    def "Creating a token with #problem answers 400 with IExceptionInfo and creates no token"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> response = create(cookie, requestBody)

        then:
        response.statusCode() == 400
        isExceptionInfo(json(response))
        countOf('token') == 0

        where:
        problem                      | requestBody
        'a missing name'             | [organisation: 'acme']
        'a blank name'               | [organisation: 'acme', name: '   ']
        'a 101-character name'       | [organisation: 'acme', name: 'n' * 101]
        'a missing organisation'     | [name: 'CI']
    }

    // TC4
    def "A 100-character name and a name with spaces around it are accepted, the latter stored trimmed"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> longest = create(cookie, [organisation: 'acme', name: 'n' * 100])
        HttpResponse<String> padded = create(cookie, [organisation: 'acme', name: '  CI  '])

        then:
        longest.statusCode() == 201
        (json(longest).token as Map).name == 'n' * 100
        padded.statusCode() == 201
        (json(padded).token as Map).name == 'CI'
        jdbc.queryForList('select name from token order by id', String) == ['n' * 100, 'CI']
    }

    // TC5
    def "Listing acme's tokens answers its two, newest first, revoked included, with the six properties and no secret"() {
        given:
        User creator = users.signedIn('github', '1', 'octocat', 'The Octocat', AVATAR_URL)
        Team acme = teams.seen('github', '10', 'acme', null)
        Team beta = teams.seen('github', '20', 'beta', null)
        CreatedToken older = tokens.create(acme, creator, 'older')
        CreatedToken newer = tokens.create(acme, creator, 'newer')
        tokens.create(beta, creator, 'elsewhere')
        tokens.revoke(older.token())
        String cookie = signIn()

        when:
        HttpResponse<String> response = list(cookie, 'acme')

        then:
        response.statusCode() == 200
        List<Map> listed = jsonList(response)
        listed*.id == [newer.token().id, older.token().id]
        listed*.name == ['newer', 'older']
        listed.every { it.keySet() == ['id', 'name', 'prefix', 'createdAt', 'createdBy', 'revokedAt'] as Set }
        listed*.createdBy == ['octocat', 'octocat']
        listed*.prefix == [newer.secret().substring(5, 13), older.secret().substring(5, 13)]
        listed[0].revokedAt == null
        listed[1].revokedAt != null

        and:
        !response.body().contains(newer.secret())
        !response.body().contains(older.secret())
    }

    // TC6
    def "Another member of acme lists a token its colleague created, and becomes a member of the Team"() {
        given:
        String cookieOfA = signIn()
        HttpResponse<String> creation = create(cookieOfA, [organisation: 'acme', name: 'CI'])
        assert creation.statusCode() == 201
        Map created = json(creation)
        MockGitHub.userIs(2, 'hubot', 'Hubot', AVATAR_URL)
        String cookieOfB = signIn()

        when:
        HttpResponse<String> response = list(cookieOfB, 'acme')

        then:
        response.statusCode() == 200
        List<Map> listed = jsonList(response)
        listed*.id == [(created.token as Map).id]
        listed*.createdBy == ['octocat']
        membersOfOrganisation(10L) == ['hubot', 'octocat']
    }

    // TC7
    def "Listing the tokens of an organisation that is not in the session answers 403"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> response = list(cookie, 'zeta')

        then:
        response.statusCode() == 403
        isExceptionInfo(json(response))
    }

    // TC7
    def "Listing acme's tokens before it has any answers 200 and an empty list"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> response = list(cookie, 'acme')

        then:
        response.statusCode() == 200
        jsonList(response) == []
    }

    // TC8
    def "Revoking an acme token answers 204 and ends it; revoking again answers 204 and changes nothing"() {
        given:
        User creator = users.signedIn('github', '1', 'octocat', 'The Octocat', AVATAR_URL)
        CreatedToken created = tokens.create(teams.seen('github', '10', 'acme', null), creator, 'CI')
        long id = created.token().id
        String cookie = signIn()

        when:
        HttpResponse<String> first = revoke(cookie, id)

        then:
        first.statusCode() == 204
        first.body() == ''
        Object revokedAt = revokedAtOf(id)
        revokedAt != null
        tokens.active(created.secret()).isEmpty()

        when:
        sleep(20)
        HttpResponse<String> second = revoke(cookie, id)

        then:
        second.statusCode() == 204
        revokedAtOf(id) == revokedAt
        tokens.active(created.secret()).isEmpty()
    }

    // TC9
    def "Revoking a token of a Team outside the session, or an unknown token, answers 404 with IExceptionInfo"() {
        given:
        User creator = users.signedIn('github', '1', 'octocat', 'The Octocat', AVATAR_URL)
        CreatedToken foreign = tokens.create(teams.seen('github', '30', 'zeta', null), creator, 'CI')
        String cookie = signIn()

        when:
        HttpResponse<String> ofOtherTeam = revoke(cookie, foreign.token().id)
        HttpResponse<String> unknown = revoke(cookie, 987654321L)

        then:
        ofOtherTeam.statusCode() == 404
        isExceptionInfo(json(ofOtherTeam))
        unknown.statusCode() == 404
        isExceptionInfo(json(unknown))

        and: 'the foreign token stays active'
        tokens.active(foreign.secret()).isPresent()
        revokedAtOf(foreign.token().id) == null
    }

    // TC10
    def "Without a session POST, GET and DELETE answer an empty 401"() {
        given:
        User creator = users.signedIn('github', '1', 'octocat', 'The Octocat', AVATAR_URL)
        CreatedToken existing = tokens.create(teams.seen('github', '10', 'acme', null), creator, 'CI')

        when:
        HttpResponse<String> post = create(null, [organisation: 'acme', name: 'CI'])
        HttpResponse<String> get = list(null, 'acme')
        HttpResponse<String> delete = revoke(null, existing.token().id)

        then:
        [post, get, delete].every { it.statusCode() == 401 && it.body() == '' }
        [post, get, delete].every { it.headers().firstValue('Location').isEmpty() }

        and:
        countOf('token') == 1
        revokedAtOf(existing.token().id) == null
    }

    // TC11
    def "A form-encoded POST answers 415 and creates no token"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> response = send('POST', TOKEN_PATH, cookie, 'application/x-www-form-urlencoded',
                'organisation=acme&name=CI')

        then:
        response.statusCode() == 415
        countOf('token') == 0
    }

    // TC12
    def "The session cookie set at sign-in carries SameSite=Lax"() {
        when:
        Started started = startSignIn()
        HttpResponse<String> callback = callback(started, "code=abc&state=${started.state()}")
        List<String> cookies = (started.response.headers().allValues('Set-Cookie') + callback.headers().allValues('Set-Cookie'))
                .findAll { it.startsWith('JSESSIONID=') }

        then:
        !cookies.isEmpty()
        cookies.every { it.toLowerCase().contains('samesite=lax') }
    }

    // TC13
    def "Creation and revocation log an INFO line each and never the secret"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> creation = create(cookie, [organisation: 'acme', name: 'CI'])

        then:
        creation.statusCode() == 201
        Map created = json(creation)
        long id = (created.token as Map).id
        String secret = created.secret

        when:
        HttpResponse<String> revoked = revoke(cookie, id)

        then:
        revoked.statusCode() == 204
        List<String> info = log.messages(Level.INFO)
        info.contains("Token created: id=${id} team=acme by=octocat".toString())
        info.contains("Token revoked: id=${id} by=octocat".toString())
        !log.everything().contains(secret)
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

    private HttpResponse<String> create(String cookie, Map requestBody) {
        send('POST', TOKEN_PATH, cookie, JSON, JsonOutput.toJson(requestBody))
    }

    private HttpResponse<String> list(String cookie, String organisation) {
        send('GET', "${TOKEN_PATH}?organisation=${organisation}", cookie, null, null)
    }

    private HttpResponse<String> revoke(String cookie, long id) {
        send('DELETE', "${TOKEN_PATH}/${id}", cookie, null, null)
    }

    private HttpResponse<String> send(String method, String path, String cookie, String contentType, String requestBody) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(apiUrl(path)))
                .method(method, requestBody == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(requestBody))
        if (cookie) {
            request.header('Cookie', cookie)
        }
        if (contentType) {
            request.header('Content-Type', contentType)
        }
        browser.send(request.build(), HttpResponse.BodyHandlers.ofString())
    }

    private static Map json(HttpResponse<String> response) {
        new JsonSlurper().parseText(response.body()) as Map
    }

    private static List<Map> jsonList(HttpResponse<String> response) {
        new JsonSlurper().parseText(response.body()) as List<Map>
    }

    private static boolean isExceptionInfo(Map body) {
        body.message instanceof String && !(body.message as String).isBlank() &&
                body.description instanceof String && !(body.description as String).isBlank()
    }

    private int countOf(String table) {
        jdbc.queryForObject("select count(*) from ${table}".toString(), Integer)
    }

    private Object revokedAtOf(long id) {
        jdbc.queryForObject('select revoked_at from token where id = ?', Object, id)
    }

    private Long providerIdOfTeamOfToken(long id) {
        jdbc.queryForObject('select t.provider_id from token k join team t on t.id = k.team_id where k.id = ?', Long, id)
    }

    /** The logins of the users that are members of the GitHub organisation's Team, sorted. */
    private List<String> membersOfOrganisation(long organisationId) {
        jdbc.queryForList('''
                select u.login
                from team_member m
                join team t on t.id = m.team_id
                join app_user u on u.id = m.user_id
                where t.provider = 'github' and t.provider_id::text = ?
                order by u.login
                ''', String, String.valueOf(organisationId))
    }
}
