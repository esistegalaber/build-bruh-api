package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.auth.api.model.IOrganisation
import com.egalaber.buildbruh.auth.domain.User
import com.egalaber.buildbruh.auth.service.UserService
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.context.SecurityContextImpl
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.core.user.DefaultOAuth2User
import spock.lang.Specification

/** What the endpoint makes of the session's organisations attribute, also when it is missing or odd. */
class UserEndpointImplOrganisationsSpec extends Specification {

    UserService users = Mock()
    UserEndpointImpl endpoint = new UserEndpointImpl(users)

    def cleanup() {
        SecurityContextHolder.clearContext()
    }

    private List<IOrganisation> organisationsOfSession(Map<String, Object> attributes) {
        SecurityContextHolder.setContext(new SecurityContextImpl(
                new OAuth2AuthenticationToken(new DefaultOAuth2User([], attributes, 'id'), [], 'github')))
        users.byProviderUserId('github', 1L) >> Optional.of(new User(provider: 'github', providerUserId: 1L, login: 'ada'))
        endpoint.getSignedInUser().organisations()
    }

    def "A session without the organisations attribute has none"() {
        expect:
        organisationsOfSession([id: 1, login: 'ada']) == []
    }

    def "Entries without a text login are left out and a missing avatar is null"() {
        expect:
        organisationsOfSession([id: 1, login: 'ada', organisations: [[login: 'b'], [avatarUrl: 'x'], 'text', [login: 7]]]) ==
                [new IOrganisation('b', null)]
    }

    def "An attribute that is not a list gives none"() {
        expect:
        organisationsOfSession([id: 1, login: 'ada', organisations: 'many']) == []
    }
}
