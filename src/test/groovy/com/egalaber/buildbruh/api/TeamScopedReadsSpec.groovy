package com.egalaber.buildbruh.api

import static com.egalaber.buildbruh.api.model.ApiModels.aBuild
import static com.egalaber.buildbruh.api.model.ApiModels.aBuildNumber
import static com.egalaber.buildbruh.api.model.ApiModels.aBuildSearch
import static com.egalaber.buildbruh.api.model.ApiModels.aDeployment
import static com.egalaber.buildbruh.api.model.ApiModels.aDeploymentSearch

import com.egalaber.buildbruh.api.model.IBuild
import com.egalaber.buildbruh.api.model.IBuildBruhStats
import com.egalaber.buildbruh.api.model.IBuildNumber
import com.egalaber.buildbruh.api.model.IBuildSearchResult
import com.egalaber.buildbruh.api.model.IDeployment
import com.egalaber.buildbruh.api.model.IDeploymentSearchResult
import com.egalaber.buildbruh.api.model.IProject
import com.egalaber.buildbruh.api.model.ISearchData

/**
 * What every Team sees of /api/v1: lists, searches, stats, search data and build numbers count only the rows of the
 * request's Team. test-team has the projects backend, backoffice, frontend and abandoned (inactive), three servers and
 * three deployments, other-team a project backend, a branch main and a server other-server.
 */
class TeamScopedReadsSpec extends BaseTeamScopedSpec {

    @Override
    Closure dbState() {
        return credentials({
            build('backend', 'main', 1)
            build('backoffice', 'main', 1)
            build('frontend', 'main', 1)
            project('abandoned') {
                active false
            }
            buildNumber('backend', 'main', 10)
            server 'testserver'
            server 'staging'
            server 'prod-1'
            3.times {
                deployment('testserver') {
                    builds 'backend/main#1'
                }
            }
        }, {
            branch('backend', 'main')
            server 'other-server'
        })
    }

    /** What other-team registers for the reads: two builds of the project scoped. */
    private List<IBuild> otherTeamRegistersBuilds() {
        IBuild first = registerBuild(other, 'scoped', 'main', 1)
        IBuild second = registerBuild(other, 'scoped', 'main', 2)
        awaitTracked('scoped', 'main')
        [first, second]
    }

    // TC1
    def "GET /projects lists only the projects of the request's Team, and both Teams have their own backend"() {
        when:
        IProject[] others = other.getForEntity("${baseUrl()}/projects", IProject[]).body
        IProject[] mine = restTemplate.getForEntity("${baseUrl()}/projects", IProject[]).body

        then: 'other-team sees its backend and nothing else'
        others*.name == ['backend']
        others*.id == [written.project('other-team', 'backend').id]
        others[0].branches*.name == ['main']

        and: 'test-team sees its own projects, with its own backend'
        mine*.name.sort() == ['abandoned', 'backend', 'backoffice', 'frontend']
        mine.find { it.name == 'backend' }.id == written.project('test-team', 'backend').id
    }

    // TC4
    def "build-numbers/next counts backend/main separately in each Team"() {
        given:
        String url = "${baseUrl()}/build-numbers/next"
        IBuildNumber next = aBuildNumber(project: 'backend', branch: 'main')

        when:
        IBuildNumber otherFirst = other.postForEntity(url, next, IBuildNumber).body
        IBuildNumber mine = restTemplate.postForEntity(url, next, IBuildNumber).body
        IBuildNumber otherSecond = other.postForEntity(url, next, IBuildNumber).body
        IBuildNumber otherCurrent = other.getForEntity("${baseUrl()}/build-numbers/current/backend/main", IBuildNumber).body

        then: 'other-team starts at 1; test-team goes on from its 10'
        otherFirst.number == 1
        otherSecond.number == 2
        otherCurrent.number == 2
        mine.number == 11
    }

    // TC6
    def "stats count only the rows of the request's Team"() {
        given:
        IBuildBruhStats before = restTemplate.getForEntity("${baseUrl()}/stats", IBuildBruhStats).body

        when:
        otherTeamRegistersBuilds()
        IBuildBruhStats others = other.getForEntity("${baseUrl()}/stats", IBuildBruhStats).body
        IBuildBruhStats mine = restTemplate.getForEntity("${baseUrl()}/stats", IBuildBruhStats).body

        then: 'its backend and scoped; its main and scoped/main; the 2 builds'
        others.numberOfProjects == 2
        others.numberOfBranches == 2
        others.numberOfBuilds == 2

        and: 'test-team is as before'
        mine == before
        before.numberOfProjects == 4
    }

    // TC6
    def "search-data lists only the projects and branches of the request's Team"() {
        when:
        otherTeamRegistersBuilds()
        ISearchData others = other.getForEntity("${baseUrl()}/search-data", ISearchData).body
        ISearchData mine = restTemplate.getForEntity("${baseUrl()}/search-data", ISearchData).body

        then:
        others.projectNames.sort() == ['backend', 'scoped']
        others.projectBranches.keySet().sort() == ['backend', 'scoped']

        and:
        !mine.projectNames.contains('scoped')
        mine.projectNames.sort() == ['backend', 'backoffice', 'frontend']
        mine.projectBranches['backend'].every { it != 'scoped' }
    }

    // TC6
    def "builds/search finds only the builds of the request's Team"() {
        given:
        IBuildSearchResult before = restTemplate.postForEntity("${baseUrl()}/builds/search",
                aBuildSearch(pageSize: 100), IBuildSearchResult).body

        when:
        List<IBuild> registered = otherTeamRegistersBuilds()
        IBuildSearchResult others = other.postForEntity("${baseUrl()}/builds/search",
                aBuildSearch(pageSize: 100), IBuildSearchResult).body
        IBuildSearchResult othersBackend = other.postForEntity("${baseUrl()}/builds/search",
                aBuildSearch(project: 'backend'), IBuildSearchResult).body
        IBuildSearchResult mine = restTemplate.postForEntity("${baseUrl()}/builds/search",
                aBuildSearch(pageSize: 100), IBuildSearchResult).body
        IBuildSearchResult mineScoped = restTemplate.postForEntity("${baseUrl()}/builds/search",
                aBuildSearch(project: 'scoped'), IBuildSearchResult).body

        then: 'other-team finds its 2 builds, and none of test-team\'s backend'
        others.totalElements == 2
        others.data*.id.sort() == registered*.id.sort()
        othersBackend.totalElements == 0

        and: 'test-team finds what it found before, and nothing of scoped'
        mine.totalElements == before.totalElements
        mine.data*.id.sort() == before.data*.id.sort()
        mineScoped.totalElements == 0
    }

    // TC6
    def "deployments/search finds only the deployments of the request's Team"() {
        given:
        List<IBuild> registered = otherTeamRegistersBuilds()

        when:
        IDeployment deployed = other.postForEntity("${baseUrl()}/deployments",
                aDeployment(serverName: 'other-server', builds: [aBuild(id: registered[0].id)]), IDeployment).body
        IDeploymentSearchResult others = other.postForEntity("${baseUrl()}/deployments/search",
                aDeploymentSearch(pageSize: 100), IDeploymentSearchResult).body
        IDeploymentSearchResult othersOnTestserver = other.postForEntity("${baseUrl()}/deployments/search",
                aDeploymentSearch(serverName: 'testserver'), IDeploymentSearchResult).body
        IDeploymentSearchResult mine = restTemplate.postForEntity("${baseUrl()}/deployments/search",
                aDeploymentSearch(pageSize: 100), IDeploymentSearchResult).body
        IDeploymentSearchResult mineOnOtherServer = restTemplate.postForEntity("${baseUrl()}/deployments/search",
                aDeploymentSearch(serverName: 'other-server'), IDeploymentSearchResult).body

        then:
        deployed.builds*.id == [registered[0].id]
        others.totalElements == 1
        othersOnTestserver.totalElements == 0

        and: 'test-team has its 3 declared deployments'
        mine.totalElements == 3
        mineOnOtherServer.totalElements == 0
    }
}
