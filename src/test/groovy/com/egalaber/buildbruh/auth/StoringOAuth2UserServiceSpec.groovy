package com.egalaber.buildbruh.auth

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
import org.springframework.transaction.TransactionSystemException
import spock.lang.Specification

/** The pieces of storing the signed-in user that the REST specs don't reach. */
class StoringOAuth2UserServiceSpec extends Specification {

    UserService users = Mock()
    MembershipService memberships = Mock()
    OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate = Mock()
    /** GitHub's organisations address, where nothing answers: these specs are about storing the user. */
    static final String NO_ORGANISATIONS_ADDRESS = 'http://localhost:1/user/orgs'
    StoringOAuth2UserService service = new StoringOAuth2UserService(delegate, users, memberships, [new GitHubSignInProvider(NO_ORGANISATIONS_ADDRESS)])

    private static OAuth2UserRequest request() {
        def registration = CommonOAuth2Provider.GITHUB.getBuilder('github').clientId('id').clientSecret('secret').build()
        def token = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, 'gho_test', Instant.now(), Instant.now().plusSeconds(60))
        new OAuth2UserRequest(registration, token)
    }

    private static OAuth2User githubUser(Map<String, Object> attributes) {
        new DefaultOAuth2User([], attributes, 'id')
    }

    def "A Long id is stored as it is, and the principal holds GitHub's attributes plus the organisations"() {
        given:
        OAuth2User github = githubUser([id: 5_000_000_000L, login: 'ada', name: 'Ada', avatar_url: 'https://a/1'])
        delegate.loadUser(_) >> github

        when:
        OAuth2User loaded = service.loadUser(request())

        then:
        loaded.attributes == github.attributes + [organisations: [[login: 'ada', avatarUrl: 'https://a/1', id: 5_000_000_000L]]]
        1 * users.signedIn('github', 5_000_000_000L, 'ada', 'Ada', 'https://a/1')
    }

    def "A name or an avatar that isn't text is stored as null"() {
        given:
        delegate.loadUser(_) >> githubUser([id: 1, login: 'ada', name: 7])

        when:
        service.loadUser(request())

        then:
        1 * users.signedIn('github', 1L, 'ada', null, null)
    }

    def "A user without a numeric id or a login can't be stored"() {
        given:
        delegate.loadUser(_) >> githubUser(attributes)

        when:
        service.loadUser(request())

        then:
        OAuth2AuthenticationException e = thrown()
        e.error.errorCode == 'user_not_stored'
        0 * users._

        where:
        attributes << [[id: 'one', login: 'ada'], [id: 1, name: 'Ada']]
    }

    def "A database or transaction error becomes user_not_stored, without its message"() {
        given:
        delegate.loadUser(_) >> githubUser([id: 1, login: 'ada'])
        users.signedIn(*_) >> { throw failure }

        when:
        service.loadUser(request())

        then:
        OAuth2AuthenticationException e = thrown()
        e.error.errorCode == 'user_not_stored'
        e.error.description == null

        where:
        failure << [new DataIntegrityViolationException('insert into app_user ... secret'),
                    new TransactionSystemException('commit failed')]
    }

    // TC10 (store-team-memberships)
    def "Each organisation of the principal carries GitHub's id, and one without a numeric id is left out"() {
        given:
        MockGitHub.reset()
        MockGitHub.organisationsAre([
                MockGitHub.organisation('acme', 10L, 'https://avatars.example/o/10'),
                MockGitHub.organisation('big', 5_000_000_000L, null),
                [login: 'no-id', avatar_url: null],
                [login: 'text-id', id: 'seven', avatar_url: null]])
        delegate.loadUser(_) >> githubUser([id: 1, login: 'ada'])
        users.signedIn(*_) >> new User(id: 1L, provider: 'github', providerUserId: 1L, login: 'ada')
        StoringOAuth2UserService withOrganisations = new StoringOAuth2UserService(
                delegate, users, memberships, [new GitHubSignInProvider(MockGitHub.url('/user/orgs'))])

        when:
        OAuth2User loaded = withOrganisations.loadUser(request())

        then:
        List<Map> organisations = loaded.getAttribute('organisations')
        organisations*.login == ['ada', 'acme', 'big']
        organisations*.avatarUrl == [null, 'https://avatars.example/o/10', null]
        organisations.every { it.id instanceof Number }
        organisations*.id*.longValue() == [1L, 10L, 5_000_000_000L]
    }
}
