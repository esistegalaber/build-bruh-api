package com.egalaber.buildbruh.api.v1.impl

import static com.egalaber.buildbruh.api.model.ApiModels.aBuild
import static com.egalaber.buildbruh.api.model.ApiModels.aDeployment
import static com.egalaber.buildbruh.api.model.ApiModels.aDeploymentLabel
import static com.egalaber.buildbruh.api.model.ApiModels.aDeploymentSearch

import com.egalaber.buildbruh.api.BaseRestSpec
import com.egalaber.buildbruh.api.model.IDeployment
import com.egalaber.buildbruh.api.model.IDeploymentSearch
import com.egalaber.buildbruh.api.model.IDeploymentSearchResult
import com.egalaber.buildbruh.core.domain.BuildLabel
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

class DeploymentEndpointImplSpec extends BaseRestSpec {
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
                builds: [aBuild(id: 1), aBuild(id: 2), aBuild(id: 3)],
                labels: [aDeploymentLabel(key: 'additional', value: 'info')]
        )

        when:
        ResponseEntity<IDeployment> responseEntity = restTemplate.postForEntity(CREATE_URL, newDeployment, IDeployment)

        then:
        responseEntity.getStatusCode() == HttpStatus.OK

        and:
        responseEntity.getBody().builds.size() > 0

        and:
        responseEntity.getBody().labels.size() > 0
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
                builds: [aBuild(id: 1)],
                labels: [aDeploymentLabel(key: 'additional', value: 'info')]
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

    def "AddLabelsToBuilds"() {
        given:
        String ADD_BUILD_LABELS_URL = "${baseUrl()}/deployments/add-labels-to-builds/1"
        def labelList = [
                new BuildLabel(key: 'test.42.status', value: 'broken'),
                new BuildLabel(key: 'test.42.triggered', value: 'josip')
        ]
        when:
        ResponseEntity<IDeployment> updated = restTemplate.postForEntity(ADD_BUILD_LABELS_URL, labelList, IDeployment.class)

        then:
        updated.getStatusCode() == HttpStatus.OK

        and:
        !updated.getBody().builds().isEmpty()
    }
}
