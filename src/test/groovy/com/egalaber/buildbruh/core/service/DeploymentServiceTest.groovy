package com.egalaber.buildbruh.core.service

import static com.egalaber.buildbruh.api.model.ApiModels.aBuild
import static com.egalaber.buildbruh.api.model.ApiModels.aDeployment
import static com.egalaber.buildbruh.api.model.ApiModels.aDeploymentSearch

import com.egalaber.buildbruh.BaseBuildBruhSpec
import com.egalaber.buildbruh.api.fault.DataNotFoundException
import com.egalaber.buildbruh.api.model.IDeployment
import com.egalaber.buildbruh.api.model.IDeploymentSearch
import com.egalaber.buildbruh.api.model.IDeploymentSearchResult
import jakarta.persistence.EntityManager
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import spock.lang.Subject
import spock.lang.Unroll

class DeploymentServiceTest extends BaseBuildBruhSpec {
    @Subject
    @Autowired
    DeploymentService deploymentService

    @Autowired
    EntityManager entityManager

    @Autowired
    JdbcTemplate jdbcTemplate

    /**
     * backend/main builds 1-3; the servers testserver (three deployments, the newest first), staging (one) and prod-1
     * (none).
     */
    @Override
    Closure dbState() {
        return credentials({
            (1..3).each { n ->
                build('backend', 'main', n)
            }
            server 'testserver'
            server 'staging'
            server 'prod-1'
            (1..3).each { days ->
                deployment('testserver') {
                    builds 'backend/main#' + days
                    deployedAt Instant.now().minus(days, ChronoUnit.DAYS)
                }
            }
            deployment('staging') {
                builds 'backend/main#1'
                deployedAt Instant.now().minus(5, ChronoUnit.DAYS)
            }
        })
    }

    private Long buildId(long number) {
        written.build('test-team', 'backend', 'main', number).id
    }

    def "deployedAt is stored in UTC, whatever the JVM's time zone"() {
        given: 'a JVM far from UTC'
        TimeZone original = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone('Pacific/Kiritimati')) // UTC+14
        Instant before = Instant.now().truncatedTo(ChronoUnit.SECONDS)

        when:
        IDeployment created = deploymentService.create(aDeployment(serverName: 'prod-1', builds: [aBuild(id: buildId(1))]))
        entityManager.flush()
        // The column is a timestamptz, which the driver would hand over in the JVM's zone: ask for the UTC wall-clock time
        LocalDateTime column = jdbcTemplate.queryForObject(
                "SELECT deployed_at AT TIME ZONE 'UTC' FROM deployment WHERE id = ?", LocalDateTime, created.id)

        then: 'the column holds the UTC wall-clock time of the instant'
        column.toInstant(ZoneOffset.UTC) == created.deployedAt
        and: 'that instant is now'
        !created.deployedAt.isBefore(before)
        !created.deployedAt.isAfter(Instant.now())

        cleanup:
        TimeZone.setDefault(original)
    }

    def "Create"() {
        given:
        String serverName = "prod-1"
        IDeployment newDeployment = aDeployment(
                serverName: serverName,
                builds: [aBuild(id: buildId(1)), aBuild(id: buildId(2)), aBuild(id: buildId(3))]
        )
        when:
        IDeployment created = deploymentService.create(newDeployment)

        then:
        created.id
        and:
        created.deployedAt
        and:
        created.builds.size() == 3
    }

    def "Create on new Server"() {
        given:
        String serverName = "new-prod-3"
        IDeployment newDeployment = aDeployment(
                serverName: serverName,
                builds: [aBuild(id: buildId(1)), aBuild(id: buildId(2)), aBuild(id: buildId(3))]
        )
        when:
        IDeployment created = deploymentService.create(newDeployment)

        then:
        created.id
        and:
        created.deployedAt
        and:
        created.builds.size() == 3
    }

    @Unroll("#message")
    def "Search"() {
        given:
        IDeploymentSearch search = aDeploymentSearch(serverName: serverName)

        when:
        IDeploymentSearchResult result = deploymentService.search(search)

        then:
        result
        and:
        result.data.size() == extecedResultSize

        where:
        serverName     | extecedResultSize | message
        null           | 4                 | 'Empty search working'
        'staging'      | 1                 | 'Search by serverName'
        'noSuchServer' | 0                 | 'Search by non-existing serverName'
    }

    def "Current"() {
        given: 'the server name'
        String serverName = 'testserver'

        when: 'load latest deployment'
        IDeployment deployment = deploymentService.current(serverName)

        then: 'the right one should be found'
        deployment.id == written.deployments('test-team', 'testserver')[0].id
    }

    def "Current not finding data"() {
        given: 'the server name'
        String serverName = 'prod-1'

        when: 'load latest deployment'
        deploymentService.current(serverName)

        then: 'no deployment found'
        thrown(DataNotFoundException)
    }
}
