package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.auth.domain.Team
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import spock.lang.Specification

/**
 * The tenant of Hibernate's queries is the Team of the request: the one of the TeamAuthentication in Spring Security's
 * context. Without one there is no tenant, and no root tenant either.
 */
class TeamTenantResolverSpec extends Specification {

    TeamTenantResolver resolver = new TeamTenantResolver()

    def setup() {
        SecurityContextHolder.clearContext()
    }

    def cleanup() {
        SecurityContextHolder.clearContext()
    }

    // TC7
    def "Without an authentication in the context it throws IllegalStateException"() {
        when:
        resolver.resolveCurrentTenantIdentifier()

        then:
        thrown(IllegalStateException)
    }

    // TC7
    def "With an authentication that is not a TeamAuthentication it throws IllegalStateException"() {
        given:
        SecurityContextHolder.context.authentication = new UsernamePasswordAuthenticationToken('someone', 'secret', [])

        when:
        resolver.resolveCurrentTenantIdentifier()

        then:
        thrown(IllegalStateException)
    }

    // TC7
    def "With a TeamAuthentication it returns the id of its Team"() {
        given:
        Team team = new Team()
        team.id = 42L
        team.login = 'acme'
        SecurityContextHolder.context.authentication = new TeamAuthentication(team, null)

        expect:
        resolver.resolveCurrentTenantIdentifier() == 42L
    }
}
