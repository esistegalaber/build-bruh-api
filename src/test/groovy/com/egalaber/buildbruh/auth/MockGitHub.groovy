package com.egalaber.buildbruh.auth

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse
import static com.github.tomakehurst.wiremock.client.WireMock.get
import static com.github.tomakehurst.wiremock.client.WireMock.post
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options

import com.github.tomakehurst.wiremock.WireMockServer
import groovy.json.JsonOutput
import org.springframework.test.context.DynamicPropertyRegistry

/**
 * The mock GitHub of the sign-in specs (#68): an in-JVM WireMock that answers the token request with the access
 * token {@code gho_test} and {@code /user} with GitHub's user (id 1, login octocat, name The Octocat, an email and an
 * avatar_url). One server for the whole test JVM, so every Spring context gets the same addresses.
 */
class MockGitHub {
    static final String CLIENT_ID = 'test-client'
    static final String CLIENT_SECRET = 'test-secret'
    static final String ACCESS_TOKEN = 'gho_test'
    static final String EMAIL = 'octocat@example.com'
    static final String AVATAR_URL = 'https://avatars.example/u/1'
    /** The callback address the operator registered at GitHub: the address the browser sees, not the test's port. */
    static final String REDIRECT_URI = 'http://app.example/api/auth/login/oauth2/code/github'

    static final WireMockServer SERVER = start()

    private static WireMockServer start() {
        WireMockServer server = new WireMockServer(options().dynamicPort())
        server.start()
        Runtime.runtime.addShutdownHook(new Thread({ server.stop() }))
        server
    }

    static String url(String path) {
        "http://localhost:${SERVER.port()}${path}"
    }

    /** Points the API at the mock and configures the GitHub OAuth app, as the README says operators do. */
    static void configure(DynamicPropertyRegistry registry) {
        String prefix = 'spring.security.oauth2.client.'
        registry.add(prefix + 'registration.github.client-id') { CLIENT_ID }
        registry.add(prefix + 'registration.github.client-secret') { CLIENT_SECRET }
        registry.add(prefix + 'registration.github.redirect-uri') { REDIRECT_URI }
        registry.add(prefix + 'provider.github.authorization-uri') { url('/login/oauth/authorize') }
        registry.add(prefix + 'provider.github.token-uri') { url('/login/oauth/access_token') }
        registry.add(prefix + 'provider.github.user-info-uri') { url('/user') }
    }

    /** Back to the happy GitHub: token granted, user known. */
    static void reset() {
        SERVER.resetAll()
        SERVER.stubFor(post(urlPathEqualTo('/login/oauth/access_token')).willReturn(aResponse()
                .withHeader('Content-Type', 'application/json')
                .withBody("""{"access_token":"${ACCESS_TOKEN}","token_type":"bearer","scope":"read:user"}""")))
        SERVER.stubFor(get(urlPathEqualTo('/user')).willReturn(aResponse()
                .withHeader('Content-Type', 'application/json')
                .withBody("""{"id":1,"login":"octocat","name":"The Octocat","email":"${EMAIL}","avatar_url":"${AVATAR_URL}"}""")))
    }

    /** GitHub knowing this user instead of octocat; a null name is sent as {@code "name": null}. */
    static void userIs(long id, String login, String name, String avatarUrl) {
        SERVER.stubFor(get(urlPathEqualTo('/user')).willReturn(aResponse()
                .withHeader('Content-Type', 'application/json')
                .withBody(JsonOutput.toJson([id: id, login: login, name: name, email: EMAIL, avatar_url: avatarUrl]))))
    }

    /** GitHub refusing the code: an OAuth2 error response from the token endpoint. */
    static void tokenEndpointFails() {
        SERVER.stubFor(post(urlPathEqualTo('/login/oauth/access_token')).willReturn(aResponse()
                .withStatus(400)
                .withHeader('Content-Type', 'application/json')
                .withBody('{"error":"invalid_grant","error_description":"The code passed is incorrect or expired."}')))
    }
}
