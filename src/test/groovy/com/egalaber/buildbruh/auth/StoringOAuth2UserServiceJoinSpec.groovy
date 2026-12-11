package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockGitHub.organisation

import com.egalaber.buildbruh.auth.domain.User
import com.egalaber.buildbruh.auth.service.MembershipService
import com.egalaber.buildbruh.auth.service.UserService
import java.time.Instant
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService
import org.springframework.security.oauth2.core.OAuth2AccessToken
import org.springframework.security.oauth2.core.OAuth2AuthenticationException
import org.springframework.security.oauth2.core.user.DefaultOAuth2User
import org.springframework.security.oauth2.core.user.OAuth2User
import spock.lang.Specification

/** What the sign-in joins: the Solo-Team first, then every listed organisation; a database error fails it. */
class StoringOAuth2UserServiceJoinSpec extends Specification {

    UserService users = Mock()
    MembershipService memberships = Mock()
    OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate = Mock()
    User stored = new User(id: 1L, provider: 'github', providerUserId: '1', login: 'ada')

    private static OAuth2UserRequest request() {
        def registration = CommonOAuth2Provider.GITHUB.getBuilder('github').clientId('id').clientSecret('secret').build()
        def token = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, 'gho_test', Instant.now(), Instant.now().plusSeconds(60))
        new OAuth2UserRequest(registration, token)
    }

    private StoringOAuth2UserService serviceFor(String organisationsUri) {
        delegate.loadUser(_) >> new DefaultOAuth2User([], [id: 1, login: 'ada', avatar_url: 'https://avatars/ada'], 'id')
        users.signedIn(*_) >> stored
        new StoringOAuth2UserService(delegate, users, memberships, [new GitHubSignInProvider(organisationsUri)])
    }

    def setup() {
        MockGitHub.reset()
    }

    def "The Solo-Team is joined first, then each listed organisation"() {
        given:
        MockGitHub.organisationsAre([organisation('acme', 10L, null)])
        def service = serviceFor(MockGitHub.url('/user/orgs'))

        when:
        service.loadUser(request())

        then:
        1 * memberships.join(stored, 'github', '1', 'ada', 'https://avatars/ada')

        then:
        1 * memberships.join(stored, 'github', '10', 'acme', _)
    }

    def "After a failed organisations call only the Solo-Team is joined"() {
        given:
        MockGitHub.organisationsFailWith(500)
        def service = serviceFor(MockGitHub.url('/user/orgs'))

        when:
        service.loadUser(request())

        then:
        1 * memberships.join(stored, 'github', '1', 'ada', _)
        0 * memberships.join(*_)
    }

    def "A database error in join fails the sign-in as not stored, without its message"() {
        given:
        MockGitHub.organisationsAre([])
        def service = serviceFor(MockGitHub.url('/user/orgs'))
        memberships.join(*_) >> { throw new DataIntegrityViolationException('insert into team ... secret') }

        when:
        service.loadUser(request())

        then:
        OAuth2AuthenticationException e = thrown()
        e.error.errorCode == StoringOAuth2UserService.USER_NOT_STORED
        e.error.description == null
    }
}
