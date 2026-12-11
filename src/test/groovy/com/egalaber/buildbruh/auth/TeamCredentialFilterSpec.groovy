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
import jakarta.servlet.FilterChain
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.core.user.DefaultOAuth2User

/**
 * Which Team the /api/v1 filter makes the request's: what {@link CurrentTeam} returns while the rest of the chain runs.
 * It runs against the test database, which holds the default credentials (the Teams test-team and other-team) besides
 * the ones made here.
 */
class TeamCredentialFilterSpec extends BaseBuildBruhSpec {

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
    private Team teamInChain
    private User octocat
    private Team acme
    private Team beta

    def setup() {
        filter = new TeamCredentialFilter(tokens, users, memberships)
        octocat = users.signedIn('github', '1', 'octocat', 'The Octocat', null)
        acme = teams.seen('github', '10', 'acme', null)
        beta = teams.seen('github', '20', 'beta', null)
    }

    def cleanup() {
        SecurityContextHolder.clearContext()
    }

    // TC2
    def "An active token of acme's Team makes acme's Team the current one"() {
        given:
        CreatedToken token = tokens.create(acme, octocat, 'CI')

        when:
        run(request(authorization: 'Bearer ' + token.secret()))

        then:
        chainRan
        teamInChain.id == acme.id
        teamInChain.login == 'acme'
    }

    // TC4
    def "A session naming acme in upper case makes acme's Team the current one, and the user its member"() {
        given:
        signInWithOrganisations()
        assert !memberships.isMember(octocat, acme)

        when:
        run(request('X-Build-Bruh-Team': 'ACME'))

        then:
        chainRan
        teamInChain.id == acme.id
        teamInChain.login == 'acme'
        memberships.isMember(octocat, acme)
        !memberships.isMember(octocat, beta)
    }

    // TC6
    def "A valid token of beta's Team decides alone, whatever the session and X-Build-Bruh-Team name"() {
        given:
        CreatedToken betaToken = tokens.create(beta, octocat, 'CI')
        signInWithOrganisations()

        when:
        run(request(authorization: 'Bearer ' + betaToken.secret(), 'X-Build-Bruh-Team': 'acme'))

        then:
        chainRan
        teamInChain.id == beta.id
        teamInChain.login == 'beta'
    }

    private void run(MockHttpServletRequest request) {
        FilterChain chain = { req, res ->
            chainRan = true
            teamInChain = currentTeam.get()
        } as FilterChain
        filter.doFilter(request, new MockHttpServletResponse(), chain)
    }

    private static MockHttpServletRequest request(Map<String, String> headers) {
        MockHttpServletRequest request = new MockHttpServletRequest('GET', '/api/v1/projects')
        request.requestURI = '/api/v1/projects'
        headers.each { name, value -> request.addHeader(name == 'authorization' ? 'Authorization' : name, value) }
        request
    }

    /** A session of octocat (id 1) as GitHub's sign-in made it: their Solo-Team, acme (id 10) and beta (id 20). */
    private static void signInWithOrganisations() {
        Map attributes = [
                id: 1L,
                login: 'octocat',
                organisations: [
                        [login: 'octocat', avatarUrl: null, id: '1'],
                        [login: 'acme', avatarUrl: null, id: '10'],
                        [login: 'beta', avatarUrl: null, id: '20']]]
        def principal = new DefaultOAuth2User([new SimpleGrantedAuthority('OAUTH2_USER')], attributes, 'id')
        SecurityContextHolder.context.authentication =
                new OAuth2AuthenticationToken(principal, principal.authorities, 'github')
    }
}
