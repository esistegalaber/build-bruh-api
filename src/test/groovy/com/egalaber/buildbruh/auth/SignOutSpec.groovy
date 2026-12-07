package com.egalaber.buildbruh.auth

import java.net.http.HttpRequest
import java.net.http.HttpResponse

/**
 * POST /api/auth/logout ends the browser's session: an empty 204 without redirect, signed in or not. A GET and the
 * default /logout don't sign out. The path is outside the public contract (user contract, not served).
 */
class SignOutSpec extends BaseGitHubSignInSpec {

    // TC1
    def "POST /api/auth/logout answers an empty 204 and ends the session"() {
        given:
        String cookie = signIn()
        assert getUser(cookie).statusCode() == 200

        when:
        HttpResponse<String> response = send('POST', '/api/auth/logout', cookie)

        then:
        response.statusCode() == 204
        response.body() == ''
        response.headers().firstValue('Location').isEmpty()

        and:
        getUser(cookie).statusCode() == 401
    }

    // TC2
    def "POST /api/auth/logout without a session answers 204 too"() {
        when:
        HttpResponse<String> response = send('POST', '/api/auth/logout', null)

        then:
        response.statusCode() == 204
        response.body() == ''
    }

    // TC3 (guard: passes before the change)
    def "GET /api/auth/logout doesn't sign out"() {
        given:
        String cookie = signIn()

        when:
        send('GET', '/api/auth/logout', cookie)

        then:
        getUser(cookie).statusCode() == 200
    }

    // TC4
    def "POST /logout, Spring Security's default, doesn't sign out"() {
        given:
        String cookie = signIn()

        when:
        send('POST', '/logout', cookie)

        then:
        getUser(cookie).statusCode() == 200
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
        send('GET', '/api/auth/user', sessionCookie)
    }

    private HttpResponse<String> send(String method, String path, String sessionCookie) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(apiUrl(path)))
                .method(method, HttpRequest.BodyPublishers.noBody())
        if (sessionCookie) {
            request.header('Cookie', sessionCookie)
        }
        browser.send(request.build(), HttpResponse.BodyHandlers.ofString())
    }
}
