package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.auth.api.model.IOrganisation
import com.egalaber.buildbruh.auth.api.model.IUser
import com.egalaber.buildbruh.auth.domain.User
import com.egalaber.buildbruh.auth.service.UserService
import org.springframework.security.authentication.TestingAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.context.SecurityContextImpl
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.core.user.DefaultOAuth2User
import spock.lang.Specification

/** The pieces of serving the signed-in user that the REST specs don't reach. */
class UserEndpointImplSpec extends Specification {

    UserService users = Mock()
    UserEndpointImpl endpoint = new UserEndpointImpl(users)

    def cleanup() {
        SecurityContextHolder.clearContext()
    }

    private static void signedInAs(def authentication) {
        SecurityContextHolder.setContext(new SecurityContextImpl(authentication))
    }

    def "The mapper copies provider, login, name and avatar URL of the stored user, keeps the Solo-Team first and sorts the other organisations by login ignoring case"() {
        given:
        User user = new User(provider: 'github', providerUserId: 5L, login: 'zoe', name: 'Zoe', avatarUrl: 'https://a/1')

        expect:
        UserMapper.toApi(user, [[login: 'zoe', avatarUrl: 'https://a/1'], [login: 'zeta', avatarUrl: 'https://a/z'], [login: 'Alpha', avatarUrl: null], [login: 'beta', avatarUrl: 'https://a/b']]) ==
                new IUser(IUser.ProviderEnum.GITHUB, 'zoe', 'Zoe', 'https://a/1',
                        [new IOrganisation('zoe', 'https://a/1'), new IOrganisation('Alpha', null), new IOrganisation('beta', 'https://a/b'), new IOrganisation('zeta', 'https://a/z')])
    }

    def "A Long GitHub id of the session is looked up under the registration id of the session"() {
        given:
        signedInAs(new OAuth2AuthenticationToken(
                new DefaultOAuth2User([], [id: 5_000_000_000L, login: 'ada'], 'id'), [], 'github'))
        User user = new User(provider: 'github', providerUserId: 5_000_000_000L, login: 'ada')

        when:
        IUser body = endpoint.getSignedInUser()

        then:
        1 * users.byProviderUserId('github', 5_000_000_000L) >> Optional.of(user)
        body.login() == 'ada'
    }

    def "A session that is not an OAuth2 sign-in is not signed in"() {
        given:
        signedInAs(new TestingAuthenticationToken('someone', 'secret'))

        when:
        endpoint.getSignedInUser()

        then:
        thrown(NotSignedInException)
        0 * users._
    }

    def "A session without a GitHub id is not signed in"() {
        given:
        signedInAs(new OAuth2AuthenticationToken(new DefaultOAuth2User([], [login: 'ada'], 'login'), [], 'github'))

        when:
        endpoint.getSignedInUser()

        then:
        thrown(NotSignedInException)
        0 * users._
    }

    def "signOut is never reached: Spring Security's logout answers POST /api/auth/logout first"() {
        when:
        endpoint.signOut()

        then:
        thrown(UnsupportedOperationException)
    }
}
