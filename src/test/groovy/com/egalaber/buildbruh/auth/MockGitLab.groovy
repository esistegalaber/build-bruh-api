package com.egalaber.buildbruh.auth

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo
import static com.github.tomakehurst.wiremock.client.WireMock.get
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import static com.github.tomakehurst.wiremock.client.WireMock.post
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.verification.LoggedRequest
import groovy.json.JsonOutput
import org.springframework.test.context.DynamicPropertyRegistry

/**
 * The mock GitLab.com of the GitLab sign-in specs: an in-JVM WireMock that answers the token request with the access
 * token {@code glpat_test}, {@code /api/v4/user} with GitLab's user (id {@link #USER_ID}, username
 * {@link #USERNAME}, name, an email and an avatar_url), {@code /api/v4/namespaces/<username>} with the user's
 * personal namespace (id {@link #NAMESPACE_ID}) and {@code /api/v4/groups} with two top-level groups, {@code acme}
 * (id 7) and {@code beta} (id 8). The namespace and the groups are answered only to a request that carries the access
 * token and, for the groups, asks for exactly the top-level groups the user is a member of (at most 30). One server
 * for the whole test JVM, so every Spring context gets the same addresses. All its addresses sit below one origin,
 * the API's own paths below {@code /api/v4}, as on GitLab.com.
 */
class MockGitLab {
    static final String CLIENT_ID = 'test-gitlab-client'
    static final String CLIENT_SECRET = 'test-gitlab-secret'
    static final String ACCESS_TOKEN = 'glpat_test'
    static final String SCOPE = 'read_api'
    static final long USER_ID = 42L
    static final String USERNAME = 'tanuki'
    static final String NAME = 'Tanuki Fox'
    static final String AVATAR_URL = 'https://gitlab.example/uploads/user/avatar/42/tanuki.png'
    static final long NAMESPACE_ID = 500L
    /** The callback address the operator registered at GitLab: the address the browser sees, not the test's port. */
    static final String REDIRECT_URI = 'http://app.example/api/auth/login/oauth2/code/gitlab'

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

    /**
     * Points the API at the mock and configures the GitLab OAuth application, as the README says operators do: the
     * client ID and secret, the scope and the redirect address; GitLab is no built-in provider of Spring Boot, so the
     * grant type is set too. The provider's addresses are the mock's, and the user's name attribute is what the API's
     * provider defaults set (it is set here too, so the registration is complete wherever the defaults are).
     */
    static void configure(DynamicPropertyRegistry registry) {
        String prefix = 'spring.security.oauth2.client.'
        registry.add(prefix + 'registration.gitlab.client-id') { CLIENT_ID }
        registry.add(prefix + 'registration.gitlab.client-secret') { CLIENT_SECRET }
        registry.add(prefix + 'registration.gitlab.authorization-grant-type') { 'authorization_code' }
        registry.add(prefix + 'registration.gitlab.scope') { SCOPE }
        registry.add(prefix + 'registration.gitlab.redirect-uri') { REDIRECT_URI }
        registry.add(prefix + 'provider.gitlab.authorization-uri') { url('/oauth/authorize') }
        registry.add(prefix + 'provider.gitlab.token-uri') { url('/oauth/token') }
        registry.add(prefix + 'provider.gitlab.user-info-uri') { url('/api/v4/user') }
        registry.add(prefix + 'provider.gitlab.user-name-attribute') { 'username' }
        registry.add('buildbruh.auth.gitlab.groups-uri') { url('/api/v4/groups') }
    }

    /** Back to the happy GitLab: token granted, user tanuki known, her namespace and two groups listed. */
    static void reset() {
        SERVER.resetAll()
        SERVER.stubFor(post(urlPathEqualTo('/oauth/token')).willReturn(aResponse()
                .withHeader('Content-Type', 'application/json')
                .withBody("""{"access_token":"${ACCESS_TOKEN}","token_type":"Bearer","scope":"${SCOPE}"}""")))
        userIs(USER_ID, USERNAME, NAME, AVATAR_URL)
        namespaceIs(USERNAME, NAMESPACE_ID)
        groupsAre([group('acme', 7L, 'https://gitlab.example/uploads/group/avatar/7/acme.png'), group('beta', 8L, null)])
    }

    /** A top-level group as GitLab's /groups lists it: more than the path, the avatar_url and the id, which are all that is read. */
    static Map group(String path, long id, String avatarUrl) {
        [id: id, name: "Group ${path}".toString(), path: path, full_path: path, avatar_url: avatarUrl, visibility: 'private']
    }

    /** GitLab knowing this user; a null name is sent as {@code "name": null}. */
    static void userIs(long id, String username, String name, String avatarUrl) {
        SERVER.stubFor(get(urlPathEqualTo('/api/v4/user')).willReturn(aResponse()
                .withHeader('Content-Type', 'application/json')
                .withBody(JsonOutput.toJson([id: id, username: username, name: name, email: 'tanuki@example.com',
                                              avatar_url: avatarUrl, state: 'active']))))
    }

    /** GitLab answering the namespace request of this user's personal namespace with this id. */
    static void namespaceIs(String username, long id) {
        SERVER.stubFor(get(urlPathEqualTo("/api/v4/namespaces/${username}".toString()))
                .withHeader('Authorization', equalTo('Bearer ' + ACCESS_TOKEN))
                .willReturn(aResponse()
                        .withHeader('Content-Type', 'application/json')
                        .withBody(JsonOutput.toJson([id: id, name: username, path: username, kind: 'user',
                                                      full_path: username]))))
    }

    /** GitLab answering the namespace request of the user tanuki with this error status. */
    static void namespaceFailsWith(int status) {
        SERVER.stubFor(get(urlPathEqualTo("/api/v4/namespaces/${USERNAME}".toString())).willReturn(aResponse()
                .withStatus(status)
                .withHeader('Content-Type', 'application/json')
                .withBody('{"message":"namespace-error-body-from-gitlab"}')))
    }

    /** GitLab listing these top-level groups (maps as from {@link #group}) for the user, in this order. */
    static void groupsAre(List<Map> groups) {
        SERVER.stubFor(get(urlPathEqualTo('/api/v4/groups'))
                .withQueryParam('top_level_only', equalTo('true'))
                .withQueryParam('min_access_level', equalTo('10'))
                .withQueryParam('per_page', equalTo('30'))
                .withHeader('Authorization', equalTo('Bearer ' + ACCESS_TOKEN))
                .willReturn(aResponse()
                        .withHeader('Content-Type', 'application/json')
                        .withBody(JsonOutput.toJson(groups))))
    }

    /** GitLab answering the groups request with this error status. */
    static void groupsFailWith(int status) {
        SERVER.stubFor(get(urlPathEqualTo('/api/v4/groups')).willReturn(aResponse()
                .withStatus(status)
                .withHeader('Content-Type', 'application/json')
                .withBody('{"message":"groups-error-body-from-gitlab"}')))
    }

    /** The groups requests GitLab got so far. */
    static List<LoggedRequest> groupRequests() {
        SERVER.findAll(getRequestedFor(urlPathEqualTo('/api/v4/groups')))
    }

    /** GitLab refusing the code: an OAuth2 error response from the token endpoint. */
    static void tokenEndpointFails() {
        SERVER.stubFor(post(urlPathEqualTo('/oauth/token')).willReturn(aResponse()
                .withStatus(400)
                .withHeader('Content-Type', 'application/json')
                .withBody('{"error":"invalid_grant","error_description":"The provided authorization grant is invalid."}')))
    }
}
