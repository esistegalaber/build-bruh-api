package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.api.BaseRestSpec
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.web.util.UriComponentsBuilder
import org.springframework.web.util.UriUtils

/**
 * A browser for the GitHub sign-in specs (#68): it never follows a redirect, keeps the session cookie, and plays
 * GitHub's side of the callback. The API is configured for GitHub, pointed at {@link MockGitHub}.
 * <p>
 * This is a context of its own, which stays cached while the next one starts: a random port, because BaseRestSpec's
 * real port 8080 would still be taken by the first context.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class BaseGitHubSignInSpec extends BaseRestSpec {
    HttpClient browser = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build()
    CapturedLog log

    @Autowired
    JdbcTemplate baseJdbc

    @DynamicPropertySource
    static void gitHubIsConfigured(DynamicPropertyRegistry registry) {
        MockGitHub.configure(registry)
    }

    def setup() {
        // testdata.sql holds the test token, Team and user of the REST specs: the sign-in specs work with the tables
        // empty, and sign in with sessions, not with that token
        // the core rows go first: they belong to the Teams
        ['label_definition_value_style', 'label_definition_allowed_value', 'label_definition', 'setting', 'deployed_builds',
         'deployment_label', 'deployment', 'server', 'build_template_labels', 'build_template', 'build_set_template',
         'build_number', 'build_label', 'build', 'branch', 'project'].each { baseJdbc.update("delete from ${it}".toString()) }
        baseJdbc.update('delete from token')
        baseJdbc.update('delete from team_member')
        baseJdbc.update('delete from team')
        baseJdbc.update('delete from app_user')
        MockGitHub.reset()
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
                HttpRequest.newBuilder(URI.create(apiUrl('/api/auth/oauth2/authorization/github'))).GET().build(),
                HttpResponse.BodyHandlers.ofString())
        String cookie = response.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first()
        new Started(response: response, sessionCookie: cookie)
    }

    /** GitHub sending the browser back with these query parameters, in the session that started the sign-in. */
    protected HttpResponse<String> callback(Started started, String query) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(apiUrl("/api/auth/login/oauth2/code/github?${query}"))).GET()
        if (started.sessionCookie) {
            request.header('Cookie', started.sessionCookie)
        }
        browser.send(request.build(), HttpResponse.BodyHandlers.ofString())
    }

    /** Where a redirect points, as the browser would resolve it against the address it asked. */
    protected String redirectedTo(HttpResponse<String> response) {
        URI.create(apiUrl('/')).resolve(response.headers().firstValue('Location').orElse('')).toString()
    }
}
