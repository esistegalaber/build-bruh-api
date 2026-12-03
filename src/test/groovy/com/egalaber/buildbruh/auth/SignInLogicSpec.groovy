package com.egalaber.buildbruh.auth

import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider
import org.springframework.security.oauth2.client.registration.ClientRegistration
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository
import org.springframework.security.oauth2.core.OAuth2AuthenticationException
import org.springframework.security.oauth2.core.OAuth2Error
import spock.lang.Specification

/** The pieces of GitHub sign-in that the REST specs don't reach (#68). */
class SignInLogicSpec extends Specification {

    private static ClientRegistration.Builder github() {
        CommonOAuth2Provider.GITHUB.getBuilder('github').clientId('id').clientSecret('secret')
    }

    def "The success line names only the id, login and name, and the other attribute names, sorted"() {
        expect:
        SignInSuccessHandler.describe([id: 7, login: 'ada', name: null, email: 'ada@example.com', bio: 'x', url: 'y']) ==
                'GitHub sign-in: id=7 login=ada name=null attributes=[bio, email, url]'
    }

    def "A failure with a description names the code and the description"() {
        expect:
        SignInFailureHandler.describe(new OAuth2AuthenticationException(new OAuth2Error('invalid_grant', 'Expired', null))) ==
                'invalid_grant: Expired'
    }

    def "A failure without a description names only the code"() {
        expect:
        SignInFailureHandler.describe(new OAuth2AuthenticationException(new OAuth2Error('access_denied'))) == 'access_denied'
    }

    def "Any other failure names its kind, never its message"() {
        expect:
        SignInFailureHandler.describe(new BadCredentialsException('secret-in-message')) == 'BadCredentialsException'
    }

    def "Without a registration or a repository there is no GitHub sign-in"() {
        expect:
        SecurityConfig.gitHubRegistration(null) == null
        SecurityConfig.gitHubRegistration(new InMemoryClientRegistrationRepository(
                CommonOAuth2Provider.GOOGLE.getBuilder('google').clientId('id').clientSecret('secret').build())) == null
    }

    def "The callback address defaults to our path under /api/auth"() {
        when:
        ClientRegistration registration = SecurityConfig.gitHubRegistration(
                new InMemoryClientRegistrationRepository(github().build()))

        then:
        registration.redirectUri == '{baseUrl}/api/auth/login/oauth2/code/{registrationId}'
    }

    def "A callback address the operator set is kept"() {
        when:
        ClientRegistration registration = SecurityConfig.gitHubRegistration(
                new InMemoryClientRegistrationRepository(github().redirectUri('https://bruh.example/cb').build()))

        then:
        registration.redirectUri == 'https://bruh.example/cb'
    }
}
