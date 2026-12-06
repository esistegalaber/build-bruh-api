package com.egalaber.buildbruh.api.v1.impl

import static com.egalaber.buildbruh.api.model.ApiModels.aBuild
import static com.egalaber.buildbruh.api.model.ApiModels.aDeployment
import static com.egalaber.buildbruh.api.model.ApiModels.aDeploymentSearch

import com.egalaber.buildbruh.api.BaseRestSpec
import com.egalaber.buildbruh.api.model.IDeployment
import com.egalaber.buildbruh.api.model.IDeploymentSearch
import com.egalaber.buildbruh.api.model.IDeploymentSearchResult
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

class DeploymentEndpointImplSpec extends BaseRestSpec {

    /** backend/main builds 1-3, and two deployments of them on testserver, the newer one first. */
    @Override
    Closure dbState() {
        return credentials({
            (1..3).each { n ->
                build('backend', 'main', n)
            }
            server 'testserver'
            deployment('testserver') {
                builds 'backend/main#3', 'backend/main#2'
                deployedAt Instant.now().minus(1, ChronoUnit.DAYS)
            }
            deployment('testserver') {
                builds 'backend/main#1'
                deployedAt Instant.now().minus(2, ChronoUnit.DAYS)
            }
        })
    }

    private Long buildId(long number) {
        written.build('test-team', 'backend', 'main', number).id
    }
    def "Search"() {
        given:
        IDeploymentSearch search = aDeploymentSearch()
        String SEARCH_URL = "${baseUrl()}/deployments/search"

        when:
        ResponseEntity<IDeploymentSearchResult> responseEntity = restTemplate.postForEntity(SEARCH_URL, search, IDeploymentSearchResult)

        then:
        responseEntity.getStatusCode() == HttpStatus.OK

        and:
        !responseEntity.getBody().data.isEmpty()
    }

    def "CreateDeployment"() {
        given:
        String CREATE_URL = "${baseUrl()}/deployments"
        String serverName = "prod-1"
        IDeployment newDeployment = aDeployment(
                serverName: serverName,
                builds: [aBuild(id: buildId(1)), aBuild(id: buildId(2)), aBuild(id: buildId(3))]
        )

        when:
        ResponseEntity<IDeployment> responseEntity = restTemplate.postForEntity(CREATE_URL, newDeployment, IDeployment)

        then:
        responseEntity.getStatusCode() == HttpStatus.OK

        and:
        responseEntity.getBody().builds.size() > 0
    }

    def "CurrentDeployment"() {
        given:
        String CURRENT_URL = "${baseUrl()}/deployments/testserver"

        when:
        ResponseEntity<IDeployment> current = restTemplate.getForEntity(CURRENT_URL, IDeployment.class)

        then:
        current.getStatusCode() == HttpStatus.OK

        and:
        !current.getBody().builds().isEmpty()
    }

    def "deployedAt is sent in UTC, with a Z"() {
        when: 'reading the raw JSON, not a deserialized IDeployment'
        ResponseEntity<Map> current = restTemplate.getForEntity("${baseUrl()}/deployments/testserver", Map)
        ResponseEntity<Map> found = restTemplate.postForEntity("${baseUrl()}/deployments/search", aDeploymentSearch(), Map)

        then:
        current.getBody().deployedAt ==~ /\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?Z/
        and:
        found.getBody().data.every { it.deployedAt ==~ /\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?Z/ }
        and:
        !found.getBody().data.isEmpty()
    }

    // TC1 (a one-in-a-million chance of an all-zero fraction is accepted)
    def "A created deployment's deployedAt has microseconds and is the same when read again"() {
        given:
        String serverName = 'prod-1'
        IDeployment newDeployment = aDeployment(
                serverName: serverName,
                builds: [aBuild(id: buildId(1))]
        )

        when: 'creating it and reading it again, as raw JSON'
        ResponseEntity<Map> created = restTemplate.postForEntity("${baseUrl()}/deployments", newDeployment, Map)
        ResponseEntity<Map> read = restTemplate.getForEntity("${baseUrl()}/deployments/${serverName}", Map)

        then:
        created.getStatusCode() == HttpStatus.OK
        read.getStatusCode() == HttpStatus.OK

        and: 'the fraction has at most 6 digits and is not all zeros'
        def matcher = created.getBody().deployedAt =~ /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.(\d{1,6})Z$/
        matcher.matches()
        matcher.group(1) =~ /[1-9]/

        and: 'the read shows the value the create response showed'
        read.getBody().deployedAt == created.getBody().deployedAt
    }

    // TC4 (task data-contract), updated by task store-data: the data is stored now
    def "A deployment created with data reads back with that data"() {
        given:
        Map deployment = [serverName: 'prod-1', builds: [[id: buildId(1)]], data: [a: 1]]

        when:
        ResponseEntity<Map> created = restTemplate.postForEntity("${baseUrl()}/deployments", deployment, Map)
        ResponseEntity<Map> read = restTemplate.getForEntity("${baseUrl()}/deployments/prod-1", Map)

        then:
        created.statusCode == HttpStatus.OK
        read.statusCode == HttpStatus.OK
        read.body.id == created.body.id

        and: 'the data sent is stored and returned'
        read.body.data == [a: 1]
    }

    // TC4 (task merge-data), replaces TC5 of task data-contract
    def "merge-data-to-builds answers 404 not-found for an unknown deployment and for a deployment of another Team, and changes nothing"() {
        given:
        String url = "${baseUrl()}/deployments/merge-data-to-builds"
        Long deploymentId = written.deployments('test-team', 'testserver')[0].id
        Map data = [a: 1]

        when:
        ResponseEntity<Map> unknown = restTemplate.postForEntity("${url}/-1", data, Map)
        ResponseEntity<Map> ofAnotherTeam = otherTeam().postForEntity("${url}/${deploymentId}", data, Map)
        Map deployment = restTemplate.postForEntity("${baseUrl()}/deployments/search", aDeploymentSearch(pageSize: 100), Map)
                .body.data.find { it.id == deploymentId }

        then:
        unknown.statusCode == HttpStatus.NOT_FOUND
        unknown.body.key == 'not-found'

        and:
        ofAnotherTeam.statusCode == HttpStatus.NOT_FOUND
        ofAnotherTeam.body.key == 'not-found'

        and: 'no build of the deployment of test-team has the data'
        deployment.builds
        deployment.builds.every { it.data == [:] }
    }

    // TC6 (task merge-data)
    def "merge-data-to-builds merges into every build of the deployment and leaves the deployment's own data as it was"() {
        given: 'two builds with different data, deployed together with data of their own'
        Map buildA = restTemplate.postForEntity("${baseUrl()}/builds/create",
                [project: 'backend', branch: 'merge-deploy', buildNumber: 1, data: [a: 1, git: [sha: 'a1']]], Map).body
        Map buildB = restTemplate.postForEntity("${baseUrl()}/builds/create",
                [project: 'frontend', branch: 'merge-deploy', buildNumber: 1, data: [b: 2, qa: 'pending']], Map).body
        Map deployment = restTemplate.postForEntity("${baseUrl()}/deployments",
                [serverName: 'merge-server', builds: [[id: buildA.id], [id: buildB.id]], data: [own: true, qa: 'none']], Map).body
        assert deployment.id

        when:
        ResponseEntity<Map> merged = restTemplate.postForEntity("${baseUrl()}/deployments/merge-data-to-builds/${deployment.id}",
                [qa: 'passed'], Map)
        Map readA = restTemplate.getForEntity("${baseUrl()}/builds/${buildA.id}", Map).body
        Map readB = restTemplate.getForEntity("${baseUrl()}/builds/${buildB.id}", Map).body
        Map current = restTemplate.getForEntity("${baseUrl()}/deployments/merge-server", Map).body

        then: 'the answer is the deployment with its builds merged'
        merged.statusCode == HttpStatus.OK
        merged.body.id == deployment.id
        merged.body.serverName == 'merge-server'
        merged.body.builds.collectEntries { [(it.id): it.data] } ==
                [(buildA.id): [a: 1, git: [sha: 'a1'], qa: 'passed'], (buildB.id): [b: 2, qa: 'passed']]

        and: 'the builds read again have the same'
        readA.data == [a: 1, git: [sha: 'a1'], qa: 'passed']
        readB.data == [b: 2, qa: 'passed']

        and: "the deployment's own data is unchanged"
        merged.body.data == [own: true, qa: 'none']
        current.data == [own: true, qa: 'none']
    }

    // TC7 (task merge-data)
    def "merge-data-to-builds that would take one build over 64 KiB answers 400 invalid-request and changes neither build"() {
        given: 'a build 10 bytes under the limit and a small one, deployed together'
        Map big = [pad: 'x' * (64 * 1024 - 20)]
        Map small = [b: 2]
        Map buildA = restTemplate.postForEntity("${baseUrl()}/builds/create",
                [project: 'backend', branch: 'merge-deploy', buildNumber: 2, data: big], Map).body
        Map buildB = restTemplate.postForEntity("${baseUrl()}/builds/create",
                [project: 'frontend', branch: 'merge-deploy', buildNumber: 2, data: small], Map).body
        Map deployment = restTemplate.postForEntity("${baseUrl()}/deployments",
                [serverName: 'merge-server', builds: [[id: buildA.id], [id: buildB.id]]], Map).body
        assert deployment.id

        when:
        ResponseEntity<Map> merged = restTemplate.postForEntity("${baseUrl()}/deployments/merge-data-to-builds/${deployment.id}",
                [more: 'y' * 100], Map)
        Map readA = restTemplate.getForEntity("${baseUrl()}/builds/${buildA.id}", Map).body
        Map readB = restTemplate.getForEntity("${baseUrl()}/builds/${buildB.id}", Map).body

        then:
        merged.statusCode == HttpStatus.BAD_REQUEST
        merged.body.key == 'invalid-request'
        merged.body.message.contains('64 KiB')

        and: 'neither build changed (a summary, not the 64 KiB, goes into a failure message)'
        String comparison = readA.data == big ? 'same' : "differs: ${readA.data.keySet()}"
        comparison == 'same'
        readB.data == small
    }
}
