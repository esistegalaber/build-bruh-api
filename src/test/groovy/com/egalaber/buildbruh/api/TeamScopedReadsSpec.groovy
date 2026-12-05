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
import com.egalaber.buildbruh.api.model.ILabelDefinitionChange
import com.egalaber.buildbruh.api.model.ILabelViolation
import com.egalaber.buildbruh.api.model.IProject
import com.egalaber.buildbruh.api.model.ISearchData
import com.egalaber.buildbruh.api.model.LabelTarget
import com.egalaber.buildbruh.api.model.LabelViolationReason
import org.springframework.boot.resttestclient.TestRestTemplate
import org.springframework.http.HttpEntity
import org.springframework.http.HttpMethod
import org.springframework.http.ResponseEntity

/**
 * What every Team sees of /api/v1: lists, searches, stats, search data, label usage and violations and build numbers
 * count only the rows of the request's Team. test-team has the data of testdata.sql, other-team a project backend,
 * a branch main, a server other-server and a label definition other-label.
 */
class TeamScopedReadsSpec extends BaseTeamScopedSpec {

    /** What other-team registers for the reads: two builds of the project scoped, with labels that don't fit an enum. */
    private List<IBuild> otherTeamRegistersBuilds() {
        IBuild first = registerBuild(other, 'scoped', 'main', 1, ['integration-test': 'broken'])
        IBuild second = registerBuild(other, 'scoped', 'main', 2, ['integration-test': 'flaky'])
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
        others*.id == [5L]
        others[0].branches*.name == ['main']

        and: 'test-team sees its own projects, with its own backend'
        mine*.name.sort() == ['abandoned', 'backend', 'backoffice', 'frontend']
        mine.find { it.name == 'backend' }.id == 1L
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

        then: 'its backend and scoped; its main and scoped/main; the 2 builds with 1 label each'
        others.numberOfProjects == 2
        others.numberOfBranches == 2
        others.numberOfBuilds == 2
        others.numberOfLabels == 2

        and: 'test-team is as before'
        mine == before
        before.numberOfProjects == 4
    }

    // TC6
    def "search-data lists only the projects, label keys and label definitions of the request's Team"() {
        when:
        otherTeamRegistersBuilds()
        ISearchData others = other.getForEntity("${baseUrl()}/search-data", ISearchData).body
        ISearchData mine = restTemplate.getForEntity("${baseUrl()}/search-data", ISearchData).body

        then:
        others.projectNames.sort() == ['backend', 'scoped']
        others.projectBranches.keySet().sort() == ['backend', 'scoped']
        others.labelKeys == ['integration-test']
        others.labelDefinitions*.key == ['other-label']

        and:
        !mine.projectNames.contains('scoped')
        mine.projectNames.sort() == ['backend', 'backoffice', 'frontend']
        mine.labelDefinitions*.key == ['integration-test', 'jenkins-build', 'revision']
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

        and: 'test-team has its 11 deployments of testdata.sql'
        mine.totalElements == 11
        mineOnOtherServer.totalElements == 0
    }

    // TC6
    def "The label usage behind a label definition and label-violations count only the labels of the request's Team"() {
        given: 'other-team has 2 builds with integration-test = broken and flaky; test-team has 45 broken ones (testdata.sql)'
        otherTeamRegistersBuilds()
        Map onlyOk = [type: 'ENUM', appliesTo: ['BUILD'], allowedValues: ['ok']]

        when: 'each Team checks what an ENUM of just ok would reject'
        ILabelDefinitionChange othersCheck = put(other, "${baseUrl()}/label-definitions/integration-test?dryRun=true", onlyOk)
        ILabelDefinitionChange mineCheck = put(restTemplate, "${baseUrl()}/label-definitions/integration-test?dryRun=true", onlyOk)

        then:
        othersCheck.violations == [
                new ILabelViolation('integration-test', 'broken', LabelTarget.BUILD, LabelViolationReason.INVALID_VALUE, 1L),
                new ILabelViolation('integration-test', 'flaky', LabelTarget.BUILD, LabelViolationReason.INVALID_VALUE, 1L)]
        mineCheck.violations == [
                new ILabelViolation('integration-test', 'broken', LabelTarget.BUILD, LabelViolationReason.INVALID_VALUE, 45L)]

        when: 'other-team then defines integration-test that way for real'
        put(other, "${baseUrl()}/label-definitions/integration-test", onlyOk)
        ILabelViolation[] othersViolations = other.getForEntity("${baseUrl()}/label-violations", ILabelViolation[]).body
        ILabelViolation[] mineViolations = restTemplate.getForEntity("${baseUrl()}/label-violations", ILabelViolation[]).body

        then: 'its report has its 2, and test-team, whose definition is untouched, has none'
        othersViolations as List == othersCheck.violations
        mineViolations as List == []
    }

    private static ILabelDefinitionChange put(TestRestTemplate client, String url, Map body) {
        ResponseEntity<ILabelDefinitionChange> response = client.exchange(url, HttpMethod.PUT, new HttpEntity<>(body), ILabelDefinitionChange)
        assert response.statusCode.value() == 200
        response.body
    }
}
