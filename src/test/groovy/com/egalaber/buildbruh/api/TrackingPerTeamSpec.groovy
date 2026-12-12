package com.egalaber.buildbruh.api

import com.egalaber.buildbruh.api.model.IProject
import groovy.transform.TypeChecked
import spock.util.concurrent.PollingConditions

/** Two Teams can each have a project of the same name. */
class TrackingPerTeamSpec extends BaseTrackingSpec {

    /** other-team has the project backend; test-team has none. */
    @Override
    @TypeChecked
    void buildBruhState() {
        testTeam()
        otherTeam().project('backend')
    }

    // TC5 (guard)
    def "Each Team lists its own project of the same name once"() {
        when: 'test-team creates a build of backend and main'
        int status = createBuild(restTemplate, 'backend', 'main', 1)

        then:
        status == 200

        and: 'test-team lists its own backend once (polled: this guard is about the Team, not the timing)'
        new PollingConditions(timeout: 10).eventually {
            List<IProject> mine = projects(restTemplate).findAll { it.name == 'backend' }
            assert mine.size() == 1
            assert mine[0].branches*.name == ['main']
        }

        and: 'other-team lists its own backend once, without the branch'
        List<IProject> others = projects(otherTeamClient()).findAll { it.name == 'backend' }
        others.size() == 1
        others[0].branches == []

        and: 'they are two projects'
        projects(restTemplate).find { it.name == 'backend' }.id != others[0].id
    }
}
