package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.auth.domain.User
import com.egalaber.buildbruh.auth.service.MembershipService
import com.egalaber.buildbruh.auth.service.UserService
import java.time.Instant
import org.springframework.security.oauth2.client.registration.ClientRegistration
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.OAuth2AccessToken
import org.springframework.security.oauth2.core.OAuth2AuthenticationException
import org.springframework.security.oauth2.core.user.DefaultOAuth2User
import org.springframework.security.oauth2.core.user.OAuth2User
import spock.lang.Specification

/** The pieces of the GitLab sign-in that the REST specs don't reach, against the mock GitLab. */
class GitLabSignInProviderSpec extends Specification {

    GitLabSignInProvider provider = new GitLabSignInProvider(MockGitLab.url('/api/v4/groups'))

    def setup() {
        MockGitLab.reset()
    }

    def "A group without a numeric id or a path is left out, an avatar that isn't text is read as none"() {
        given:
        MockGitLab.groupsAre([
                MockGitLab.group('acme', 7L, 'https://gitlab.example/g/acme.png'),
                MockGitLab.group('big', 5_000_000_000L, null),
                [path: 'no-id', avatar_url: null],
                [path: 'text-id', id: 'seven'],
                [id: 9L, avatar_url: null],
                [path: 'odd-avatar', id: 10L, avatar_url: 5]])

        when:
        SignInProvider.Organisations organisations = provider.organisations(MockGitLab.ACCESS_TOKEN)

        then:
        organisations.read()
        organisations.entries()*.login == ['acme', 'big', 'odd-avatar']
        organisations.entries()*.id*.longValue() == [7L, 5_000_000_000L, 10L]
        organisations.entries()*.avatarUrl == ['https://gitlab.example/g/acme.png', null, null]
    }

    def "A failed groups call reads as no groups, not read"() {
        given:
        MockGitLab.groupsFailWith(500)

        when:
        SignInProvider.Organisations organisations = provider.organisations(MockGitLab.ACCESS_TOKEN)

        then:
        !organisations.read()
        organisations.entries().isEmpty()
    }

    def "A groups address nobody answers reads as not read too"() {
        expect:
        !new GitLabSignInProvider('http://localhost:1/api/v4/groups').organisations('x').read()
    }

    def "The Solo-Team is the user's namespace, with the user's login and avatar"() {
        given:
        MockGitLab.namespaceIs('tanuki', 500L)

        when:
        Map solo = provider.soloTeam([id: 42, username: 'tanuki', avatar_url: 'https://gitlab.example/a.png'], MockGitLab.ACCESS_TOKEN)

        then:
        solo == [login: 'tanuki', avatarUrl: 'https://gitlab.example/a.png', id: 500L]
    }

    def "A username is encoded in the namespace address"() {
        given:
        MockGitLab.SERVER.stubFor(com.github.tomakehurst.wiremock.client.WireMock
                .get(com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo('/api/v4/namespaces/a%20b'))
                .willReturn(com.github.tomakehurst.wiremock.client.WireMock.aResponse()
                        .withHeader('Content-Type', 'application/json')
                        .withBody('{"id":77}')))

        expect:
        provider.soloTeam([id: 1, username: 'a b'], MockGitLab.ACCESS_TOKEN).id == 77L
    }

    def "A namespace that can't be read fails the sign-in with only its kind, never GitLab's body"() {
        given:
        MockGitLab.namespaceFailsWith(404)

        when:
        provider.soloTeam([id: 42, username: 'tanuki'], MockGitLab.ACCESS_TOKEN)

        then:
        OAuth2AuthenticationException e = thrown()
        e.error.errorCode == 'namespace_not_read'
        !e.error.toString().contains('namespace-error-body-from-gitlab')
    }

    def "A namespace without a numeric id fails the sign-in"() {
        given:
        MockGitLab.namespaceIs('tanuki', 1L)
        MockGitLab.SERVER.stubFor(com.github.tomakehurst.wiremock.client.WireMock
                .get(com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo('/api/v4/namespaces/tanuki'))
                .willReturn(com.github.tomakehurst.wiremock.client.WireMock.aResponse()
                        .withHeader('Content-Type', 'application/json')
                        .withBody('{"id":"five hundred"}')))

        when:
        provider.soloTeam([id: 42, username: 'tanuki'], MockGitLab.ACCESS_TOKEN)

        then:
        OAuth2AuthenticationException e = thrown()
        e.error.errorCode == 'namespace_not_read'
    }

    def "An unreachable GitLab fails the sign-in at the namespace"() {
        when:
        new GitLabSignInProvider('http://localhost:1/api/v4/groups').soloTeam([id: 42, username: 'tanuki'], 'x')

        then:
        OAuth2AuthenticationException e = thrown()
        e.error.errorCode == 'namespace_not_read'
    }

    def "A registration this service has no provider for fails the sign-in"() {
        given:
        OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate = Mock()
        def service = new StoringOAuth2UserService(delegate, Mock(UserService), Mock(MembershipService), [provider])
        ClientRegistration registration = ClientRegistration.withRegistrationId('elsewhere')
                .clientId('id')
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri('http://app.example/cb')
                .authorizationUri('http://localhost/a')
                .tokenUri('http://localhost/t')
                .build()
        def token = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, 'x', Instant.now(), Instant.now().plusSeconds(60))

        when:
        service.loadUser(new OAuth2UserRequest(registration, token))

        then:
        OAuth2AuthenticationException e = thrown()
        e.error.errorCode == 'unknown_provider'
        0 * delegate._
    }

    def "The GitLab user is stored by the username, as the provider gitlab"() {
        given:
        UserService users = Mock()
        MembershipService memberships = Mock()
        OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate = Mock()
        delegate.loadUser(_) >> new DefaultOAuth2User([], [id: 42, username: 'tanuki', name: 'Tanuki Fox', avatar_url: 'https://a/1'], 'username')
        MockGitLab.namespaceIs('tanuki', 500L)
        def service = new StoringOAuth2UserService(delegate, users, memberships, [provider])
        ClientRegistration registration = ClientRegistration.withRegistrationId('gitlab')
                .clientId('id')
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri('http://app.example/cb')
                .authorizationUri('http://localhost/a')
                .tokenUri('http://localhost/t')
                .userNameAttributeName('username')
                .build()
        def token = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, MockGitLab.ACCESS_TOKEN, Instant.now(), Instant.now().plusSeconds(60))

        when:
        OAuth2User loaded = service.loadUser(new OAuth2UserRequest(registration, token))

        then:
        1 * users.signedIn('gitlab', 42L, 'tanuki', 'Tanuki Fox', 'https://a/1') >> new User(id: 1L)
        1 * memberships.keepOnly(_, 'gitlab', [500L, 7L, 8L] as Set)
        loaded.name == 'tanuki'
        loaded.<List<Map>>getAttribute('organisations')*.login == ['tanuki', 'acme', 'beta']
    }

    def "Without a GitLab registration there is no GitLab sign-in, and a registration without a callback gets ours"() {
        given:
        ClientRegistration gitlab = ClientRegistration.withRegistrationId('gitlab')
                .clientId('id')
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri('{baseUrl}/{action}/oauth2/code/{registrationId}')
                .authorizationUri('http://localhost/a')
                .tokenUri('http://localhost/t')
                .build()

        expect:
        SecurityConfig.gitLabRegistration(null) == null
        SecurityConfig.gitLabRegistration(new InMemoryClientRegistrationRepository(
                ClientRegistration.withClientRegistration(gitlab).registrationId('other').build())) == null
        SecurityConfig.gitLabRegistration(new InMemoryClientRegistrationRepository(gitlab)).redirectUri ==
                '{baseUrl}/api/auth/login/oauth2/code/{registrationId}'
    }
}
