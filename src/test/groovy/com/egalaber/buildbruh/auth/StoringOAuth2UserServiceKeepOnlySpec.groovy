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

/** When the sign-in drops memberships: after a successful organisations call only, with the listed ids. */
class StoringOAuth2UserServiceKeepOnlySpec extends Specification {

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
        delegate.loadUser(_) >> new DefaultOAuth2User([], [id: 1, login: 'ada'], 'id')
        users.signedIn(*_) >> stored
        new StoringOAuth2UserService(delegate, users, memberships, [new GitHubSignInProvider(organisationsUri)])
    }

    def setup() {
        MockGitHub.reset()
    }

    def "After a successful call keepOnly gets the stored user, the listed ids and the user's own id, not those of entries left out"() {
        given:
        MockGitHub.organisationsAre([organisation('acme', 10L, null), organisation('big', 5_000_000_000L, null), [login: 'no-id']])
        def service = serviceFor(MockGitHub.url('/user/orgs'))

        when:
        service.loadUser(request())

        then:
        1 * memberships.keepOnly(stored, 'github', ['1', '10', '5000000000'] as Set)
    }

    def "After a successful call listing nothing keepOnly gets only the user's own id"() {
        given:
        MockGitHub.organisationsAre([])
        def service = serviceFor(MockGitHub.url('/user/orgs'))

        when:
        service.loadUser(request())

        then:
        1 * memberships.keepOnly(stored, 'github', ['1'] as Set)
    }

    def "After a failed call keepOnly is not called"() {
        given:
        MockGitHub.organisationsFailWith(500)
        def service = serviceFor(MockGitHub.url('/user/orgs'))

        when:
        service.loadUser(request())

        then:
        0 * memberships.keepOnly(*_)
    }

    def "A database error in keepOnly fails the sign-in as not stored, without its message"() {
        given:
        MockGitHub.organisationsAre([])
        def service = serviceFor(MockGitHub.url('/user/orgs'))
        memberships.keepOnly(*_) >> { throw new DataIntegrityViolationException('delete from team_member ... secret') }

        when:
        service.loadUser(request())

        then:
        OAuth2AuthenticationException e = thrown()
        e.error.errorCode == StoringOAuth2UserService.USER_NOT_STORED
        e.error.description == null
    }
}
