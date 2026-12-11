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
 * The mock Bitbucket Cloud of the Bitbucket sign-in specs: an in-JVM WireMock that answers the token request with the
 * access token {@code bb_test}, {@code /2.0/user} with Bitbucket's user (uuid {@link #USER_UUID} with its braces,
 * nickname {@link #NICKNAME}, display name, a nested {@code links.avatar.href}) and {@code /2.0/user/workspaces} with
 * the workspaces the user can access, in Bitbucket's shape: a page whose {@code values} are {@code workspace_access}
 * objects, each holding its {@code workspace} (slug, uuid, {@code links.avatar.href}, {@code is_personal}). The
 * workspaces are answered only to a request that carries the access token. One server for the whole test JVM, so every
 * Spring context gets the same addresses. All its addresses sit below one origin, the API's own paths below
 * {@code /2.0}, as on bitbucket.org.
 */
class MockBitbucket {
    static final String CLIENT_ID = 'test-bitbucket-client'
    static final String CLIENT_SECRET = 'test-bitbucket-secret'
    static final String ACCESS_TOKEN = 'bb_test'
    static final String SCOPE = 'account'
    /** Bitbucket's ids are UUIDs, with their braces as Bitbucket returns them. */
    static final String USER_UUID = '{6f9d1b0e-1c3a-4b53-a1f5-0d3a6a1b7c01}'
    static final String NICKNAME = 'jo-nick'
    static final String DISPLAY_NAME = 'Jo Doe'
    static final String AVATAR_URL = 'https://bitbucket.example/account/jo-nick/avatar/'
    static final String JO_UUID = '{0a0a0a0a-0000-4000-8000-000000000001}'
    static final String ACME_UUID = '{0a0a0a0a-0000-4000-8000-000000000002}'
    static final String BETA_UUID = '{0a0a0a0a-0000-4000-8000-000000000003}'
    static final String OLD_UUID = '{0a0a0a0a-0000-4000-8000-000000000009}'
    /** The callback address the operator registered at Bitbucket: the address the browser sees, not the test's port. */
    static final String REDIRECT_URI = 'http://app.example/api/auth/login/oauth2/code/bitbucket'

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
     * Points the API at the mock and configures the Bitbucket OAuth consumer, as the README says operators do: the
     * client ID and secret, the scope and the redirect address; Bitbucket is no built-in provider of Spring Boot, so the
     * grant type is set too. The provider's addresses are the mock's, and the user's name attribute is what the API's
     * provider defaults set (it is set here too, so the registration is complete wherever the defaults are).
     */
    static void configure(DynamicPropertyRegistry registry) {
        String prefix = 'spring.security.oauth2.client.'
        registry.add(prefix + 'registration.bitbucket.client-id') { CLIENT_ID }
        registry.add(prefix + 'registration.bitbucket.client-secret') { CLIENT_SECRET }
        registry.add(prefix + 'registration.bitbucket.authorization-grant-type') { 'authorization_code' }
        registry.add(prefix + 'registration.bitbucket.scope') { SCOPE }
        registry.add(prefix + 'registration.bitbucket.redirect-uri') { REDIRECT_URI }
        registry.add(prefix + 'provider.bitbucket.authorization-uri') { url('/site/oauth2/authorize') }
        registry.add(prefix + 'provider.bitbucket.token-uri') { url('/site/oauth2/access_token') }
        registry.add(prefix + 'provider.bitbucket.user-info-uri') { url('/2.0/user') }
        registry.add(prefix + 'provider.bitbucket.user-name-attribute') { 'uuid' }
        registry.add('buildbruh.auth.bitbucket.workspaces-uri') { url('/2.0/user/workspaces') }
    }

    /**
     * Back to the happy Bitbucket: token granted, the user known (nickname {@link #NICKNAME}) and three workspaces
     * listed: her personal workspace {@code jo}, {@code acme} and {@code Beta}.
     */
    static void reset() {
        SERVER.resetAll()
        SERVER.stubFor(post(urlPathEqualTo('/site/oauth2/access_token')).willReturn(aResponse()
                .withHeader('Content-Type', 'application/json')
                .withBody(JsonOutput.toJson([access_token: ACCESS_TOKEN, scopes: SCOPE, token_type: 'bearer',
                                              expires_in: 7200, refresh_token: 'bb_refresh']))))
        userIs(USER_UUID, NICKNAME, DISPLAY_NAME, AVATAR_URL)
        workspacesAre([
                workspace('jo', JO_UUID, true, 'https://bitbucket.example/workspaces/jo/avatar/'),
                workspace('acme', ACME_UUID, false, 'https://bitbucket.example/workspaces/acme/avatar/'),
                workspace('Beta', BETA_UUID, false, null)])
    }

    /**
     * A workspace as {@code /2.0/user/workspaces} lists it: a {@code workspace_access} whose {@code workspace} has the
     * slug, the uuid, the avatar link (when there is one) and whether it is the user's personal workspace.
     */
    static Map workspace(String slug, String uuid, boolean personal, String avatarUrl) {
        Map links = [self: [href: "https://api.bitbucket.example/2.0/workspaces/${slug}".toString()]]
        if (avatarUrl != null) {
            links.avatar = [href: avatarUrl]
        }
        [type: 'workspace_access', administrator: personal,
         workspace: [type: 'workspace_base', slug: slug, uuid: uuid, name: "Workspace ${slug}".toString(),
                     is_personal: personal, links: links]]
    }

    /** Bitbucket knowing this user, whose avatar link is nested under {@code links.avatar.href}. */
    static void userIs(String uuid, String nickname, String displayName, String avatarUrl) {
        SERVER.stubFor(get(urlPathEqualTo('/2.0/user')).willReturn(aResponse()
                .withHeader('Content-Type', 'application/json')
                .withBody(JsonOutput.toJson([type: 'user', uuid: uuid, nickname: nickname, display_name: displayName,
                                              account_id: '557058:test', account_status: 'active',
                                              links: [self: [href: 'https://api.bitbucket.example/2.0/users/jo'],
                                                      avatar: [href: avatarUrl]]]))))
    }

    /** Bitbucket listing these workspaces (maps as from {@link #workspace}) for the user, in this order. */
    static void workspacesAre(List<Map> workspaces) {
        SERVER.stubFor(get(urlPathEqualTo('/2.0/user/workspaces'))
                .withHeader('Authorization', equalTo('Bearer ' + ACCESS_TOKEN))
                .willReturn(aResponse()
                        .withHeader('Content-Type', 'application/json')
                        .withBody(JsonOutput.toJson([pagelen: 30, page: 1, size: workspaces.size(), values: workspaces]))))
    }

    /** Bitbucket answering the workspaces request with this error status. */
    static void workspacesFailWith(int status) {
        SERVER.stubFor(get(urlPathEqualTo('/2.0/user/workspaces')).willReturn(aResponse()
                .withStatus(status)
                .withHeader('Content-Type', 'application/json')
                .withBody('{"type":"error","error":{"message":"workspaces-error-body-from-bitbucket"}}')))
    }

    /** The workspaces requests Bitbucket got so far. */
    static List<LoggedRequest> workspaceRequests() {
        SERVER.findAll(getRequestedFor(urlPathEqualTo('/2.0/user/workspaces')))
    }

    /** Bitbucket refusing the code: an OAuth2 error response from the token endpoint. */
    static void tokenEndpointFails() {
        SERVER.stubFor(post(urlPathEqualTo('/site/oauth2/access_token')).willReturn(aResponse()
                .withStatus(400)
                .withHeader('Content-Type', 'application/json')
                .withBody('{"error":"invalid_grant","error_description":"Invalid code"}')))
    }
}
