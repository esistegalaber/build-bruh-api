package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.BaseBuildBruhSpec
import com.egalaber.buildbruh.core.domain.Server
import com.egalaber.buildbruh.core.repository.BuildRepository
import com.egalaber.buildbruh.core.repository.ServerRepository
import com.egalaber.buildbruh.core.service.ServerService
import groovy.transform.TypeChecked
import org.hibernate.context.spi.CurrentTenantIdentifierResolver
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.core.context.SecurityContextHolder

/**
 * Core code without a Team fails instead of seeing nothing: Hibernate's tenant is then the no-Team id, and every call
 * of a core repository throws IllegalStateException.
 */
class TeamGuardSpec extends BaseBuildBruhSpec {

    @Autowired
    ServerRepository servers

    @Autowired
    BuildRepository builds

    @Autowired
    ServerService serverService

    @Override
    @TypeChecked
    void buildBruhState() {
        testTeam().server('testserver')
        otherTeam()
    }

    // TC7
    def "A core repository call without a Team in the context throws IllegalStateException"() {
        given:
        SecurityContextHolder.clearContext()

        when:
        repositoryCall(servers, builds)

        then:
        thrown(IllegalStateException)

        where:
        repositoryCall << [
                { s, b -> s.findAll() },
                { s, b -> s.count() },
                { s, b -> s.save(new Server()) },
                { s, b -> b.distinctProjects() }
        ]
    }

    // TC7
    def "A core service call without a Team in the context throws IllegalStateException"() {
        given:
        SecurityContextHolder.clearContext()

        when:
        serverService.all()

        then:
        thrown(IllegalStateException)
    }

    // TC7
    def "With a Team in the context the same calls work"() {
        expect:
        servers.count() > 0
    }

    // TC7
    def "Hibernate's tenant is the id of the Team, and 0 without one"() {
        given:
        CurrentTenantIdentifierResolver<Long> resolver = new HibernateTenantResolver(new TeamTenantResolver())

        expect:
        resolver.resolveCurrentTenantIdentifier() == BaseBuildBruhSpec.TEST_TEAM_ID

        when:
        SecurityContextHolder.clearContext()

        then:
        resolver.resolveCurrentTenantIdentifier() == HibernateTenantResolver.NO_TEAM
    }
}
