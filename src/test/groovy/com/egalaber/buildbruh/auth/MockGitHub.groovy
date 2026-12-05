package com.egalaber.buildbruh.auth

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse
import static com.github.tomakehurst.wiremock.client.WireMock.get
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import static com.github.tomakehurst.wiremock.client.WireMock.post
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.http.Fault
import com.github.tomakehurst.wiremock.verification.LoggedRequest
import groovy.json.JsonOutput
import org.springframework.test.context.DynamicPropertyRegistry

/**
 * The mock GitHub of the sign-in specs (#68): an in-JVM WireMock that answers the token request with the access
 * token {@code gho_test} and {@code /user} with GitHub's user (id 1, login octocat, name The Octocat, an email and an
 * avatar_url), and {@code /user/orgs} with one organisation, {@link #ORGANISATION_LOGIN}. One server for the whole test JVM, so every Spring context gets the same addresses.
 */
class MockGitHub {
    static final String CLIENT_ID = 'test-client'
    static final String CLIENT_SECRET = 'test-secret'
    static final String ACCESS_TOKEN = 'gho_test'
    static final String EMAIL = 'octocat@example.com'
    static final String AVATAR_URL = 'https://avatars.example/u/1'
    static final String ORGANISATION_LOGIN = 'acme-corp'
    static final String ORGANISATION_AVATAR_URL = 'https://avatars.example/o/10'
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
        registry.add('buildbruh.auth.github.organisations-uri') { url('/user/orgs') }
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
        organisationsAre([organisation(ORGANISATION_LOGIN, ORGANISATION_AVATAR_URL)])
    }

    /** An organisation as GitHub's /user/orgs lists it: more than login and avatar_url, which are all that is read. */
    static Map organisation(String login, String avatarUrl) {
        [login: login, id: Math.abs(login.hashCode()), avatar_url: avatarUrl, description: "About ${login}".toString()]
    }

    /** An organisation with the id GitHub knows it by, as the Team of the organisation is identified. */
    static Map organisation(String login, long id, String avatarUrl) {
        organisation(login, avatarUrl) + [id: id]
    }

    /** GitHub listing these organisations (maps as from {@link #organisation}) for the user, in this order. */
    static void organisationsAre(List<Map> organisations) {
        SERVER.stubFor(get(urlPathEqualTo('/user/orgs')).willReturn(aResponse()
                .withHeader('Content-Type', 'application/json')
                .withBody(JsonOutput.toJson(organisations))))
    }

    /** As {@link #organisationsAre}, with a Link header that points at a next page. */
    static void organisationsAreWithNextPage(List<Map> organisations) {
        SERVER.stubFor(get(urlPathEqualTo('/user/orgs')).willReturn(aResponse()
                .withHeader('Content-Type', 'application/json')
                .withHeader('Link', '<https://api.github.com/user/orgs?page=2>; rel="next", '
                        + '<https://api.github.com/user/orgs?page=2>; rel="last"')
                .withBody(JsonOutput.toJson(organisations))))
    }

    /** GitHub answering the organisations request with this error status. */
    static void organisationsFailWith(int status) {
        SERVER.stubFor(get(urlPathEqualTo('/user/orgs')).willReturn(aResponse()
                .withStatus(status)
                .withHeader('Content-Type', 'application/json')
                .withBody('{"message":"organisations-error-body-from-github"}')))
    }

    /** GitHub dropping the connection while answering the organisations request. */
    static void organisationsDropTheConnection() {
        SERVER.stubFor(get(urlPathEqualTo('/user/orgs')).willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)))
    }

    /** The organisations requests GitHub got so far. */
    static List<LoggedRequest> organisationRequests() {
        SERVER.findAll(getRequestedFor(urlPathEqualTo('/user/orgs')))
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
