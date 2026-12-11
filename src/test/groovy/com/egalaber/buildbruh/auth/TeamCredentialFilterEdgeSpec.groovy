package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.BaseBuildBruhSpec
import com.egalaber.buildbruh.auth.domain.Team
import com.egalaber.buildbruh.auth.domain.User
import com.egalaber.buildbruh.auth.service.CreatedToken
import com.egalaber.buildbruh.auth.service.CurrentTeam
import com.egalaber.buildbruh.auth.service.MembershipService
import com.egalaber.buildbruh.auth.service.TeamService
import com.egalaber.buildbruh.auth.service.TokenService
import com.egalaber.buildbruh.auth.service.UserService
import groovy.json.JsonSlurper
import jakarta.servlet.FilterChain
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContext
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.core.user.DefaultOAuth2User

/** The branches of the /api/v1 filter that the task's test cases don't reach: what it passes, refuses and leaves alone. */
class TeamCredentialFilterEdgeSpec extends BaseBuildBruhSpec {

    @Autowired
    TokenService tokens

    @Autowired
    TeamService teams

    @Autowired
    UserService users

    @Autowired
    MembershipService memberships

    @Autowired
    CurrentTeam currentTeam

    private TeamCredentialFilter filter
    private boolean chainRan
    private SecurityContext contextInChain
    private User octocat
    private Team acme

    def setup() {
        // BaseBuildBruhSpec puts test-team into the context; these specs start without a request's Team
        SecurityContextHolder.clearContext()
        filter = new TeamCredentialFilter(tokens, users, memberships)
        octocat = users.signedIn('github', '1', 'octocat', 'The Octocat', null)
        acme = teams.seen('github', '10', 'acme', null)
    }

    def cleanup() {
        SecurityContextHolder.clearContext()
    }

    def "The Bearer scheme is read in any case, and spaces around the secret are ignored"() {
        given:
        CreatedToken token = tokens.create(acme, octocat, 'CI')

        when:
        MockHttpServletResponse response = run(request('/api/v1/projects', [authorization: 'bearer   ' + token.secret() + ' ']))

        then:
        chainRan
        response.status == 200
        (contextInChain.authentication as TeamAuthentication).teamLogin == 'acme'
    }

    def "A revoked token is refused, and the chain does not run"() {
        given:
        CreatedToken token = tokens.create(acme, octocat, 'CI')
        tokens.revoke(token.token())

        when:
        MockHttpServletResponse response = run(request('/api/v1/projects', [authorization: 'Bearer ' + token.secret()]))

        then:
        !chainRan
        refusal(response) == 'Unknown or revoked token'
    }

    def "Without any credential the request is refused as having none"() {
        when:
        MockHttpServletResponse response = run(request('/api/v1/projects', [:]))

        then:
        !chainRan
        refusal(response) == 'No credential'
        response.contentType.startsWith('application/json')
    }

    def "A path outside /api/v1 goes through untouched, with the context it had"() {
        given:
        SecurityContext before = SecurityContextHolder.context

        when:
        MockHttpServletResponse response = run(request('/api/auth/user', [:]))

        then:
        chainRan
        response.status == 200
        contextInChain.is(before)
    }

    def "A path parameter does not hide /api/v1 from the filter"() {
        when:
        MockHttpServletResponse response = run(request('/api/v1;x=1/projects', [:]))

        then:
        !chainRan
        response.status == 401
    }

    def "A blank X-Build-Bruh-Team of a session is as good as none"() {
        given:
        signInWithOrganisations()

        when:
        MockHttpServletResponse response = run(request('/api/v1/projects', ['X-Build-Bruh-Team': '  ']))

        then:
        !chainRan
        refusal(response) == 'X-Build-Bruh-Team is missing'
    }

    def "A Team the session is not in is refused, and the name echoed in the reason is cut short"() {
        given:
        signInWithOrganisations()
        String longName = 'z' * 300

        when:
        MockHttpServletResponse response = run(request('/api/v1/projects', ['X-Build-Bruh-Team': longName]))

        then:
        !chainRan
        refusal(response) == 'Not a member of Team ' + ('z' * 100) + '...'
    }

    def "A session whose user is not stored any more is refused"() {
        given:
        signInWithOrganisations(999L)

        when:
        MockHttpServletResponse response = run(request('/api/v1/projects', ['X-Build-Bruh-Team': 'acme']))

        then:
        !chainRan
        refusal(response) == 'The signed-in user is not stored any more'
    }

    def "The session's own sign-in is back in the context after the request, and a session request knows its user"() {
        given:
        signInWithOrganisations()
        SecurityContext before = SecurityContextHolder.context
        def signedIn = before.authentication

        when:
        run(request('/api/v1/projects', ['X-Build-Bruh-Team': 'acme']))

        then:
        chainRan
        (contextInChain.authentication as TeamAuthentication).user.get().login == 'octocat'
        SecurityContextHolder.context.is(before)
        before.authentication.is(signedIn)
    }

    def "A token request has no user, and CurrentTeam outside such a request fails"() {
        given:
        CreatedToken token = tokens.create(acme, octocat, 'CI')

        when:
        run(request('/api/v1/projects', [authorization: 'Bearer ' + token.secret()]))

        then:
        (contextInChain.authentication as TeamAuthentication).user.empty

        when:
        currentTeam.get()

        then:
        thrown(IllegalStateException)
    }

    private MockHttpServletResponse run(MockHttpServletRequest request) {
        MockHttpServletResponse response = new MockHttpServletResponse()
        FilterChain chain = { req, res ->
            chainRan = true
            contextInChain = SecurityContextHolder.context
        } as FilterChain
        filter.doFilter(request, response, chain)
        response
    }

    private static MockHttpServletRequest request(String uri, Map<String, String> headers) {
        MockHttpServletRequest request = new MockHttpServletRequest('GET', uri)
        request.requestURI = uri
        headers.each { name, value -> request.addHeader(name == 'authorization' ? 'Authorization' : name, value) }
        request
    }

    /** The message of a 401 with key unauthorized. */
    private static String refusal(MockHttpServletResponse response) {
        assert response.status == 401
        Map body = new JsonSlurper().parseText(response.contentAsString) as Map
        assert body.key == 'unauthorized'
        body.message
    }

    /** A session of the user with this GitHub id: their own account, acme (id 10) and beta (id 20). */
    private static void signInWithOrganisations(long userId = 1L) {
        Map attributes = [
                id: userId,
                login: 'octocat',
                organisations: [
                        [login: 'octocat', avatarUrl: null, id: String.valueOf(userId)],
                        [login: 'acme', avatarUrl: null, id: '10'],
                        [login: 'beta', avatarUrl: null, id: '20']]]
        def principal = new DefaultOAuth2User([new SimpleGrantedAuthority('OAUTH2_USER')], attributes, 'id')
        SecurityContextHolder.context.authentication =
                new OAuth2AuthenticationToken(principal, principal.authorities, 'github')
    }
}
