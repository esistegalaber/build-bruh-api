package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockGitHub.AVATAR_URL
import static com.egalaber.buildbruh.auth.MockGitHub.organisation

import ch.qos.logback.classic.Level
import com.egalaber.buildbruh.auth.domain.User
import com.egalaber.buildbruh.auth.service.CreatedToken
import com.egalaber.buildbruh.auth.service.TeamService
import com.egalaber.buildbruh.auth.service.TokenService
import com.egalaber.buildbruh.auth.service.UserService
import groovy.json.JsonSlurper
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/**
 * The corners of POST, GET and DELETE /api/auth/token that TokenEndpointImplSpec's cases don't reach: malformed
 * requests, the organisation matched ignoring case when listing, revoking as a member since sign-in, a
 * session whose user is gone, and the log of a repeated revocation.
 */
class TokenEndpointEdgeSpec extends BaseGitHubSignInSpec {

    @Autowired
    TokenService tokens

    @Autowired
    TeamService teams

    @Autowired
    UserService users

    @Autowired
    JdbcTemplate jdbc

    def setup() {
        MockGitHub.organisationsAre([organisation('acme', 10L, null)])
    }

    def "A blank organisation, a body that is not JSON and an empty body each answer 400 with IExceptionInfo"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> response = send('POST', '/api/auth/token', cookie, requestBody)

        then:
        response.statusCode() == 400
        Map body = new JsonSlurper().parseText(response.body()) as Map
        !(body.message as String).isBlank()
        !(body.description as String).isBlank()
        jdbc.queryForObject('select count(*) from token', Integer) == 0

        where:
        requestBody                                  | _
        '{"organisation": "  ", "name": "CI"}'       | _
        '{"organisation": "acme", "name": '          | _
        ''                                           | _
    }

    def "Listing without the organisation, and revoking a token with an id that is no number, answer 400 with IExceptionInfo"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> response = send(method, path, cookie, null)

        then:
        response.statusCode() == 400
        Map body = new JsonSlurper().parseText(response.body()) as Map
        !(body.message as String).isBlank()
        !(body.description as String).isBlank()

        where:
        method   | path
        'GET'    | '/api/auth/token'
        'DELETE' | '/api/auth/token/abc'
    }

    def "The organisation is matched ignoring case when listing"() {
        given:
        User creator = users.signedIn('github', '1', 'octocat', 'The Octocat', AVATAR_URL)
        CreatedToken created = tokens.create(teams.seen('github', '10', 'acme', null), creator, 'CI')
        String cookie = signIn()

        when:
        HttpResponse<String> response = send('GET', '/api/auth/token?organisation=ACME', cookie, null)

        then:
        response.statusCode() == 200
        (new JsonSlurper().parseText(response.body()) as List<Map>)*.id == [created.token().id]
    }

    def "A member of the Team since sign-in revokes one of its tokens, and no second membership is added"() {
        given:
        User creator = users.signedIn('github', '2', 'hubot', 'Hubot', AVATAR_URL)
        CreatedToken created = tokens.create(teams.seen('github', '10', 'acme', null), creator, 'CI')
        String cookie = signIn()

        when:
        HttpResponse<String> response = send('DELETE', "/api/auth/token/${created.token().id}", cookie, null)

        then:
        response.statusCode() == 204
        // The memberships of the Solo-Team and of acme, both made at sign-in
        jdbc.queryForList('select u.login from team_member m join app_user u on u.id = m.user_id', String) == ['octocat', 'octocat']
    }

    def "A session that holds no organisation, because GitHub's answer could not be read, gets 404 on revoke and 403 on list"() {
        given:
        User creator = users.signedIn('github', '1', 'octocat', 'The Octocat', AVATAR_URL)
        CreatedToken created = tokens.create(teams.seen('github', '10', 'acme', null), creator, 'CI')
        MockGitHub.organisationsFailWith(500)
        String cookie = signIn()

        when:
        HttpResponse<String> revoked = send('DELETE', "/api/auth/token/${created.token().id}", cookie, null)
        HttpResponse<String> listed = send('GET', '/api/auth/token?organisation=acme', cookie, null)

        then:
        revoked.statusCode() == 404
        listed.statusCode() == 403
        tokens.active(created.secret()).isPresent()
    }

    def "A session whose user is no longer stored gets an empty 401"() {
        given:
        String cookie = signIn()
        // Signing in joined the user to their Teams: no membership may reference the user any more
        jdbc.update('delete from team_member')
        jdbc.update('delete from app_user')

        when:
        HttpResponse<String> response = send('GET', '/api/auth/token?organisation=acme', cookie, null)

        then:
        response.statusCode() == 401
        response.body() == ''
    }

    def "Revoking a token again logs nothing more"() {
        given:
        User creator = users.signedIn('github', '1', 'octocat', 'The Octocat', AVATAR_URL)
        CreatedToken created = tokens.create(teams.seen('github', '10', 'acme', null), creator, 'CI')
        String cookie = signIn()

        when:
        2.times { send('DELETE', "/api/auth/token/${created.token().id}", cookie, null) }

        then:
        log.messages(Level.INFO).count { it.startsWith('Token revoked:') } == 1
    }

    private String signIn() {
        Started started = startSignIn()
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")
        assert response.statusCode() == 302
        response.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first() ?: started.sessionCookie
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
}
