package com.egalaber.buildbruh.api

import org.springframework.http.HttpEntity
import org.springframework.http.HttpMethod
import org.springframework.http.ResponseEntity

/**
 * A row of another Team does not exist for a Team: every by-id and by-name endpoint answers 404 for it (a DELETE
 * does nothing and answers 200, as for an unknown name), and the row stays as it was.
 * Here other-team asks for rows of test-team: a build, a project and a branch, the build set main, and a server with a
 * deployment.
 */
class TeamOthersRowsSpec extends BaseTeamScopedSpec {

    @Override
    Closure dbState() {
        return credentials({
            build('backend', 'main', 1)
            buildSet('main') {
                template('backend', 'main', 1)
            }
            server 'testserver'
            deployment('testserver') {
                builds 'backend/main#1'
            }
        })
    }

    /** Every table a request here could change, in a form that can be compared. */
    private static final List<String> TABLES = ['project', 'branch', 'build', 'build_set_template', 'build_template', 'server',
                                                'deployment', 'deployed_builds']

    private Map<String, List<Map<String, Object>>> snapshot() {
        TABLES.collectEntries { table -> [(table): jdbc.queryForList("select * from ${table} order by 1, 2".toString())] }
    }

    // TC5
    def "#endpoint on a row of test-team answers #status, and the row stays unchanged"() {
        given:
        Map<String, List<Map<String, Object>>> before = snapshot()

        when:
        ResponseEntity<Map> response = other.exchange("${baseUrl()}${path(written)}", method, body == null ? null : new HttpEntity<>(body), Map)

        then:
        response.statusCode.value() == status
        status != 404 || response.body.key == 'not-found'

        and:
        snapshot() == before

        where:
        endpoint                                    | method            | path                                    | body                                    | status
        'GET builds/{id}'                           | HttpMethod.GET    | { w -> "/builds/${w.build('test-team', 'backend', 'main', 1).id}" }                  | null                                    | 404
        'POST projects/active/{id}'                 | HttpMethod.POST   | { w -> "/projects/active/${w.project('test-team', 'backend').id}" }                  | null                                    | 404
        'POST projects/inactive/{id}'               | HttpMethod.POST   | { w -> "/projects/inactive/${w.project('test-team', 'backend').id}" }                | null                                    | 404
        'POST projects/branch-active/{id}'          | HttpMethod.POST   | { w -> "/projects/branch-active/${w.branch('test-team', 'backend', 'main').id}" }    | null                                    | 404
        'POST projects/branch-inactive/{id}'        | HttpMethod.POST   | { w -> "/projects/branch-inactive/${w.branch('test-team', 'backend', 'main').id}" }  | null                                    | 404
        'GET build-sets/{name}'                     | HttpMethod.GET    | { w -> '/build-sets/main' }                                                           | null                                    | 404
        'GET build-sets/of/{name}'                  | HttpMethod.GET    | { w -> '/build-sets/of/main' }                                                        | null                                    | 404
        'GET deployments/{serverName}'              | HttpMethod.GET    | { w -> '/deployments/testserver' }                                                    | null                                    | 404
        'DELETE build-sets/{name}'                  | HttpMethod.DELETE | { w -> '/build-sets/main' }                                                           | null                                    | 200
    }
}
