package com.egalaber.buildbruh.api

import com.egalaber.buildbruh.api.model.IProject
import groovy.transform.TypeChecked

/**
 * What tracking does to a project that exists already: a new branch is created once under concurrency, and a name that
 * differs only in case finds the existing project and branch.
 */
class TrackingExistingProjectSpec extends BaseTrackingSpec {

    /** The projects racey (branch b0) and backend (branch main) of test-team. */
    @Override
    @TypeChecked
    void buildBruhState() {
        testTeam().branch('racey', 'b0').branch('backend', 'main')
        otherTeam()
    }

    // TC3
    def "Builds on a new branch of an existing project created in parallel track the branch once"() {
        given: '10 builds of racey on the new branch new-branch, with distinct numbers'
        List<Map> builds = (1..10).collect { int i -> [project: 'racey', branch: 'new-branch', number: i as long] }

        when: 'they are sent in parallel'
        List<Integer> statuses = createInParallel(builds)

        then: 'all answer 200'
        statuses == [200] * 10

        and: 'racey lists new-branch once'
        List<IProject> racey = projects(restTemplate).findAll { it.name == 'racey' }
        racey.size() == 1
        racey[0].branches*.name.findAll { it == 'new-branch' } == ['new-branch']
    }

    // TC4 (guard)
    def "A build of the same names in another case is tracked under the existing project and branch"() {
        when: 'a build of Backend and MAIN is created'
        int status = createBuild(restTemplate, 'Backend', 'MAIN', 1)

        then:
        status == 200

        and: 'one project backend with one branch main is listed, the first names seen'
        List<IProject> backend = projects(restTemplate).findAll { it.name.equalsIgnoreCase('backend') }
        backend*.name == ['backend']
        backend[0].branches*.name == ['main']
    }
}
