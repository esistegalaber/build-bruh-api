package com.egalaber.buildbruh.auth

import java.net.http.HttpRequest
import java.net.http.HttpResponse
import org.springframework.jdbc.core.JdbcTemplate

/**
 * The HTTP session lives in PostgreSQL (Spring Session JDBC), not in Tomcat's memory: a signed-in session is a row in
 * spring_session, the row decides whether the cookie signs in, and logout removes it. The mock GitHub's user has the id
 * 1, which names the principal (Spring Boot's GitHub provider takes the user's id as the name attribute).
 */
class SessionStoreSpec extends BaseGitHubSignInSpec {

    /** The principal_name of the mock GitHub's user (id 1). */
    private static final String PRINCIPAL = '1'

    // TC1
    def "A signed-in session is one row of spring_session with the user's principal_name, and its cookie signs in"() {
        when:
        String cookie = signIn()

        then:
        sessionRows(PRINCIPAL) == 1

        and:
        getUser(cookie).statusCode() == 200
    }

    // TC2
    def "A session whose spring_session row is gone is no longer signed in"() {
        given:
        String cookie = signIn()
        assert getUser(cookie).statusCode() == 200
        assert sessionRows(PRINCIPAL) == 1

        when:
        baseJdbc.update('delete from spring_session where principal_name = ?', PRINCIPAL)

        then:
        getUser(cookie).statusCode() == 401
    }

    // TC3
    def "POST /api/auth/logout removes the spring_session row and expires the JSESSIONID cookie"() {
        given:
        String cookie = signIn()
        assert sessionRows(PRINCIPAL) == 1

        when:
        HttpResponse<String> response = send('POST', '/api/auth/logout', cookie)

        then:
        response.statusCode() == 204

        and:
        sessionRows(PRINCIPAL) == 0

        and:
        response.headers().allValues('Set-Cookie').any { it.startsWith('JSESSIONID=') && it.toLowerCase().contains('max-age=0') }
    }

    /** How many sessions of this principal spring_session holds; fails on the table's absence, as the sessions are not stored then. */
    private int sessionRows(String principalName) {
        assert baseJdbc.queryForObject("select to_regclass('spring_session') is not null", Boolean),
                'the table spring_session exists'
        baseJdbc.queryForObject('select count(*) from spring_session where principal_name = ?', Integer, principalName)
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
