package com.egalaber.buildbruh.api

import com.egalaber.buildbruh.api.model.IProject

/**
 * A build of a project and branch that exist writes no tracking row and uses up no id: the next new project and branch
 * get the next ids. Starts with no projects, and creates every build through the API, so the ids don't depend on the DSL.
 */
class TrackingIdsSpec extends BaseTrackingSpec {

    // TC1
    def "Builds of an existing project and branch use up no project id and no branch id"() {
        when: 'builds alpha/main #1, #2 and #3 are created, then beta/main #1'
        List<Integer> statuses = [
                createBuild(restTemplate, 'alpha', 'main', 1),
                createBuild(restTemplate, 'alpha', 'main', 2),
                createBuild(restTemplate, 'alpha', 'main', 3),
                createBuild(restTemplate, 'beta', 'main', 1)
        ]

        then:
        statuses == [200] * 4

        and: "beta's id is alpha's id + 1"
        List<IProject> listed = projects(restTemplate)
        IProject alpha = listed.find { it.name == 'alpha' }
        IProject beta = listed.find { it.name == 'beta' }
        beta.id == alpha.id + 1

        and: "beta's main id is alpha's main id + 1"
        beta.branches.find { it.name == 'main' }.id == alpha.branches.find { it.name == 'main' }.id + 1
    }

    // TC2
    def "Builds of an existing branch use up no branch id"() {
        when: 'builds alpha/main #1 and #2 are created, then alpha/dev #3'
        List<Integer> statuses = [
                createBuild(restTemplate, 'alpha', 'main', 1),
                createBuild(restTemplate, 'alpha', 'main', 2),
                createBuild(restTemplate, 'alpha', 'dev', 3)
        ]

        then:
        statuses == [200] * 3

        and: "dev's id is main's id + 1"
        IProject alpha = projects(restTemplate).find { it.name == 'alpha' }
        alpha.branches.find { it.name == 'dev' }.id == alpha.branches.find { it.name == 'main' }.id + 1
    }
}
