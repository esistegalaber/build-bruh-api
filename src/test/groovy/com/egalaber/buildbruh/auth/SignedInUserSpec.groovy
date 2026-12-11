package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockGitHub.AVATAR_URL
import static com.egalaber.buildbruh.auth.MockGitHub.ORGANISATION_AVATAR_URL
import static com.egalaber.buildbruh.auth.MockGitHub.ORGANISATION_LOGIN

import groovy.json.JsonSlurper
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/**
 * GET /api/auth/user tells the UI who is signed in, against the mock GitHub: the stored user of the session, or an
 * empty 401 without redirect. The path is outside the public contract and is not served.
 */
class SignedInUserSpec extends BaseGitHubSignInSpec {

    @Autowired
    JdbcTemplate jdbc

    // TC1
    def "A signed-in session gets its user's provider, login, name, avatar URL and organisations and nothing else"() {
        given:
        MockGitHub.userIs(1, 'octocat', 'The Octocat', AVATAR_URL)
        String cookie = signIn()

        when:
        HttpResponse<String> response = getUser(cookie)

        then:
        response.statusCode() == 200
        Map body = new JsonSlurper().parseText(response.body()) as Map
        body.keySet() == ['provider', 'login', 'name', 'avatarUrl', 'organisations'] as Set
        body.provider == 'github'
        body.login == 'octocat'
        body.name == 'The Octocat'
        body.avatarUrl == AVATAR_URL
        body.organisations == [[login: 'octocat', avatarUrl: AVATAR_URL], [login: ORGANISATION_LOGIN, avatarUrl: ORGANISATION_AVATAR_URL]]
    }

    // TC2
    def "The body carries the stored login, not the one GitHub sent at sign-in"() {
        given:
        MockGitHub.userIs(1, 'octocat', 'The Octocat', AVATAR_URL)
        String cookie = signIn()
        jdbc.update("update app_user set login = 'renamed-in-build-bruh'")

        when:
        HttpResponse<String> response = getUser(cookie)

        then:
        response.statusCode() == 200
        Map body = new JsonSlurper().parseText(response.body()) as Map
        body.login == 'renamed-in-build-bruh'
    }

    // TC3
    def "A signed-in user without a name gets no name and keeps the avatar URL"() {
        given:
        MockGitHub.userIs(1, 'octocat', null, AVATAR_URL)
        String cookie = signIn()

        when:
        HttpResponse<String> response = getUser(cookie)

        then:
        response.statusCode() == 200
        Map body = new JsonSlurper().parseText(response.body()) as Map
        body.name == null
        body.avatarUrl == AVATAR_URL
        body.login == 'octocat'
    }

    // TC4
    def "Without a session the answer is an empty 401 and no redirect, with GitHub configured"() {
        when:
        HttpResponse<String> response = getUser(null)

        then:
        response.statusCode() == 401
        response.body() == ''
        response.headers().firstValue('Location').isEmpty()
    }

    // TC6
    def "A session whose stored user is gone gets an empty 401"() {
        given:
        MockGitHub.userIs(1, 'octocat', 'The Octocat', AVATAR_URL)
        String cookie = signIn()
        // Signing in joined the user to their Teams: no membership may reference the user any more
        jdbc.update('delete from team_member')
        jdbc.update('delete from app_user')

        when:
        HttpResponse<String> response = getUser(cookie)

        then:
        response.statusCode() == 401
        response.body() == ''
        response.headers().firstValue('Location').isEmpty()
    }

    // TC7, updated by task api-on-released-contract: the public contract is not served any more either
    def "Neither contract is served: the user contract not under /openapi or /auth-openapi, the public one not under /openapi"() {
        expect: 'the user contract is on the classpath, so the 404s below are not just a missing file'
        getClass().getResource('/auth-openapi/build-bruh-user.yaml') != null

        and:
        get('/openapi/build-bruh-user.yaml').statusCode() == 404
        get('/auth-openapi/build-bruh-user.yaml').statusCode() == 404
        get('/openapi/build-bruh-api.yaml').statusCode() != 200
    }

    /** Signs in against the mock GitHub and returns the session cookie the browser holds afterwards. */
    private String signIn() {
        Started started = startSignIn()
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")
        assert response.statusCode() == 302
        assert redirectedTo(response) == apiUrl('/home')
        // Signing in may give the session a new id: the browser keeps the cookie of the latest answer
        response.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first() ?: started.sessionCookie
    }

    private HttpResponse<String> getUser(String sessionCookie) {
        get('/api/auth/user', sessionCookie)
    }

    private HttpResponse<String> get(String path, String sessionCookie = null) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(apiUrl(path))).GET()
        if (sessionCookie) {
            request.header('Cookie', sessionCookie)
        }
        browser.send(request.build(), HttpResponse.BodyHandlers.ofString())
    }
}
