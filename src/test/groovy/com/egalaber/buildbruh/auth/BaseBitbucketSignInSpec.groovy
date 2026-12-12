package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.api.BaseRestSpec
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import groovy.transform.TypeChecked
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.web.util.UriComponentsBuilder
import org.springframework.web.util.UriUtils

/**
 * A browser for the Bitbucket sign-in specs: it never follows a redirect, keeps the session cookie, and plays Bitbucket's
 * side of the callback. The API is configured for Bitbucket only, pointed at {@link MockBitbucket}.
 * <p>
 * This is a context of its own, which stays cached while the next one starts: a random port, because BaseRestSpec's
 * real port 8080 would still be taken by the first context.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class BaseBitbucketSignInSpec extends BaseRestSpec {
    static final String TOKEN_PATH = '/api/auth/token'

    HttpClient browser = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build()
    CapturedLog log

    @DynamicPropertySource
    static void gitLabIsConfigured(DynamicPropertyRegistry registry) {
        MockBitbucket.configure(registry)
    }

    /** The sign-in specs work with the tables empty, and sign in with sessions, not with the test token. */
    @Override
    @TypeChecked
    void buildBruhState() {
    }

    def setup() {
        MockBitbucket.reset()
        log = CapturedLog.attach()
    }

    def cleanup() {
        log.detach()
    }

    /** A started sign-in: what the browser got from the start URL, to carry on with the callback. */
    static class Started {
        HttpResponse<String> response
        String sessionCookie

        String location() { response.headers().firstValue('Location').orElse(null) }

        String query(String name) {
            if (location() == null) {
                return null
            }
            String value = UriComponentsBuilder.fromUriString(location()).build().queryParams.getFirst(name)
            value == null ? null : UriUtils.decode(value, StandardCharsets.UTF_8)
        }

        String state() { query('state') }
    }

    protected String apiUrl(String path) {
        "http://localhost:${port}${path}"
    }

    protected Started startSignIn() {
        HttpResponse<String> response = browser.send(
                HttpRequest.newBuilder(URI.create(apiUrl('/api/auth/oauth2/authorization/bitbucket'))).GET().build(),
                HttpResponse.BodyHandlers.ofString())
        String cookie = response.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first()
        new Started(response: response, sessionCookie: cookie)
    }

    /** Bitbucket sending the browser back with these query parameters, in the session that started the sign-in. */
    protected HttpResponse<String> callback(Started started, String query) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(apiUrl("/api/auth/login/oauth2/code/bitbucket?${query}"))).GET()
        if (started.sessionCookie) {
            request.header('Cookie', started.sessionCookie)
        }
        browser.send(request.build(), HttpResponse.BodyHandlers.ofString())
    }

    /** The whole sign-in as the browser does it: start, then the callback with Bitbucket's code. */
    protected HttpResponse<String> signIn() {
        Started started = startSignIn()
        callback(started, "code=abc&state=${started.state()}")
    }

    /** Signs in against the mock Bitbucket as whoever it knows now, and returns the session cookie. */
    protected String signedInCookie() {
        Started started = startSignIn()
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")
        assert response.statusCode() == 302
        assert redirectedTo(response) == apiUrl('/home')
        // Signing in gives the session a new id: the browser keeps the cookie of the latest answer
        response.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first() ?: started.sessionCookie
    }

    /** Where a redirect points, as the browser would resolve it against the address it asked. */
    protected String redirectedTo(HttpResponse<String> response) {
        URI.create(apiUrl('/')).resolve(response.headers().firstValue('Location').orElse('')).toString()
    }

    protected HttpResponse<String> send(String method, String path, String cookie, String requestBody) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(apiUrl(path)))
                .method(method, requestBody == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(requestBody))
        if (cookie != null) {
            request.header('Cookie', cookie)
        }
        if (requestBody != null) {
            request.header('Content-Type', 'application/json')
        }
        browser.send(request.build(), HttpResponse.BodyHandlers.ofString())
    }

    protected HttpResponse<String> createToken(String cookie, String organisation) {
        send('POST', TOKEN_PATH, cookie, JsonOutput.toJson([organisation: organisation, name: 'CI']))
    }

    protected static Map json(HttpResponse<String> response) {
        new JsonSlurper().parseText(response.body()) as Map
    }
}
