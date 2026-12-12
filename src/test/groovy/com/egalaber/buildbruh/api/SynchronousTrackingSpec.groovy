package com.egalaber.buildbruh.api

import com.egalaber.buildbruh.api.model.IProject

/**
 * A new project and its branch exist when the request that creates the build answers, and exist once however many
 * builds arrive at once. Starts with no projects.
 */
class SynchronousTrackingSpec extends BaseTrackingSpec {

    // TC1
    def "The project and branch of a build are listed right after the build is created"() {
        when: '20 builds of 20 different new projects are created one after another, the projects read after each'
        Map<String, List<String>> listedRightAfter = [:]
        List<Integer> statuses = []
        (0..<20).each { int i ->
            statuses << createBuild(restTemplate, "project-${i}", 'main', 1)
            IProject listed = projects(restTemplate).find { it.name == "project-${i}" }
            listedRightAfter["project-${i}".toString()] = listed?.branches*.name
        }

        then:
        statuses == [200] * 20

        and: 'each time, the build\'s project is listed with its branch'
        listedRightAfter.findAll { it.value != ['main'] } == [:]
    }

    // TC2
    def "Builds of one new project created in parallel track the project and each branch once"() {
        given: '20 builds of the new project racey, on the branches b0 to b2, with distinct numbers'
        List<Map> builds = (0..<20).collect { int i -> [project: 'racey', branch: "b${i % 3}".toString(), number: i + 1L] }

        when: 'they are sent in parallel, released together by a latch'
        List<Integer> statuses = createInParallel(builds)

        then: 'all answer 200'
        statuses == [200] * 20

        and: 'racey is listed once, with b0, b1 and b2 once each'
        List<IProject> racey = projects(restTemplate).findAll { it.name == 'racey' }
        racey.size() == 1
        racey[0].branches*.name.sort(false) == ['b0', 'b1', 'b2']
    }
}
