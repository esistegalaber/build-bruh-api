package com.egalaber.buildbruh.api

import org.springframework.http.HttpEntity
import org.springframework.http.HttpMethod
import org.springframework.http.ResponseEntity

/**
 * A row of another Team does not exist for a Team: every by-id and by-name endpoint answers 404 for it (a DELETE
 * does nothing and answers 200, as for an unknown name), and the row stays as it was.
 * Here other-team asks for rows of test-team, whose ids and names are those of testdata.sql.
 */
class TeamOthersRowsSpec extends BaseTeamScopedSpec {

    /** Every table a request here could change, in a form that can be compared. */
    private static final List<String> TABLES = ['project', 'branch', 'build', 'build_label', 'build_set_template',
                                                'build_template', 'build_template_labels', 'server', 'deployment',
                                                'deployment_label', 'deployed_builds', 'label_definition',
                                                'label_definition_allowed_value', 'label_definition_value_style', 'setting']

    private Map<String, List<Map<String, Object>>> snapshot() {
        TABLES.collectEntries { table -> [(table): jdbc.queryForList("select * from ${table} order by 1, 2".toString())] }
    }

    // TC5
    def "#endpoint on a row of test-team answers #status, and the row stays unchanged"() {
        given:
        Map<String, List<Map<String, Object>>> before = snapshot()

        when:
        ResponseEntity<Map> response = other.exchange("${baseUrl()}${path}", method, body == null ? null : new HttpEntity<>(body), Map)

        then:
        response.statusCode.value() == status
        status != 404 || response.body.key == 'not-found'

        and:
        snapshot() == before

        where:
        endpoint                                    | method            | path                                    | body                                    | status
        'GET builds/{id}'                           | HttpMethod.GET    | '/builds/1'                             | null                                    | 404
        'POST builds/add-labels/{id}'               | HttpMethod.POST   | '/builds/add-labels/1'                  | [crazy: 'value']                        | 404
        'POST projects/active/{id}'                 | HttpMethod.POST   | '/projects/active/1'                    | null                                    | 404
        'POST projects/inactive/{id}'               | HttpMethod.POST   | '/projects/inactive/1'                  | null                                    | 404
        'POST projects/branch-active/{id}'          | HttpMethod.POST   | '/projects/branch-active/1'             | null                                    | 404
        'POST projects/branch-inactive/{id}'        | HttpMethod.POST   | '/projects/branch-inactive/1'           | null                                    | 404
        'GET build-sets/{name}'                     | HttpMethod.GET    | '/build-sets/main'                      | null                                    | 404
        'GET build-sets/of/{name}'                  | HttpMethod.GET    | '/build-sets/of/main'                   | null                                    | 404
        'GET deployments/{serverName}'              | HttpMethod.GET    | '/deployments/testserver'               | null                                    | 404
        'POST deployments/add-labels-to-builds/{id}' | HttpMethod.POST  | '/deployments/add-labels-to-builds/1'   | [[key: 'crazy', value: 'value']]        | 404
        'GET label-definitions/{key}'               | HttpMethod.GET    | '/label-definitions/integration-test'   | null                                    | 404
        'DELETE build-sets/{name}'                  | HttpMethod.DELETE | '/build-sets/main'                      | null                                    | 200
        'DELETE label-definitions/{key}'            | HttpMethod.DELETE | '/label-definitions/integration-test'   | null                                    | 200
    }
}
