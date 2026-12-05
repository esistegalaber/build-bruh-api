package com.egalaber.buildbruh.api.v1.impl

import static com.egalaber.buildbruh.api.model.ApiModels.*

import com.egalaber.buildbruh.api.BaseRestSpec
import com.egalaber.buildbruh.api.model.IBuild
import com.egalaber.buildbruh.api.model.IBuildSearch
import com.egalaber.buildbruh.api.model.IBuildSearchResult
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

class BuildEndpointImplSpec extends BaseRestSpec {
    def "Search"() {
        given:
        String SEARCH_URL = "${baseUrl()}/builds/search"
        IBuildSearch search = aBuildSearch(
                project: 'backend'
        )

        when:
        ResponseEntity<IBuildSearchResult> responseEntity = restTemplate.postForEntity(SEARCH_URL, search, IBuildSearchResult)

        then:
        responseEntity.statusCode == HttpStatus.OK

        and:
        !responseEntity.getBody().data.isEmpty()
    }

    def "Search accepts the sort direction in any case: #sortDirection"() {
        given: 'raw JSON, as clients such as the UI send it (the UI sends lowercase)'
        String SEARCH_URL = "${baseUrl()}/builds/search"
        Map search = [project: 'backend', branch: 'main', sortDirection: sortDirection]

        when:
        ResponseEntity<IBuildSearchResult> responseEntity = restTemplate.postForEntity(SEARCH_URL, search, IBuildSearchResult)

        then:
        responseEntity.statusCode == HttpStatus.OK

        and:
        List<Long> buildNumbers = responseEntity.getBody().data*.buildNumber
        buildNumbers.size() > 1
        buildNumbers == (ascending ? buildNumbers.sort(false) : buildNumbers.sort(false).reverse())

        where:
        sortDirection | ascending
        'asc'         | true
        'ASC'         | true
        'desc'        | false
        'Desc'        | false
    }

    def "Search rejects an unknown sort direction"() {
        when:
        ResponseEntity<Map> responseEntity = restTemplate.postForEntity("${baseUrl()}/builds/search", [sortDirection: 'sideways'], Map)

        then:
        responseEntity.statusCode == HttpStatus.BAD_REQUEST
    }

    // TC3 (guard)
    def "Search matches the project in any case"() {
        given:
        String SEARCH_URL = "${baseUrl()}/builds/search"

        when:
        IBuildSearchResult lower = restTemplate.postForEntity(SEARCH_URL, aBuildSearch(project: 'backend', pageSize: 100), IBuildSearchResult).body
        IBuildSearchResult upper = restTemplate.postForEntity(SEARCH_URL, aBuildSearch(project: 'BACKEND', pageSize: 100), IBuildSearchResult).body

        then:
        !lower.data.isEmpty()

        and:
        upper.totalElements == lower.totalElements
        upper.data*.id == lower.data*.id
    }

    def "Get"() {
        given:
        Long buildId = 1
        String GET_URL = "${baseUrl()}/builds/${buildId}"

        when:
        ResponseEntity<IBuild> responseEntity = restTemplate.getForEntity(GET_URL, IBuild)

        then:
        responseEntity.statusCode == HttpStatus.OK

        and:
        responseEntity.getBody().id == buildId
    }

    def "Get non existing Build"() {
        given:
        Long buildId = -1
        String GET_URL = "${baseUrl()}/builds/${buildId}"

        when:
        ResponseEntity<IBuild> responseEntity = restTemplate.getForEntity(GET_URL, IBuild)

        then:
        responseEntity.statusCode == HttpStatus.NOT_FOUND
    }

    def "Create"() {
        given:
        String CREATE_URL = "${baseUrl()}/builds/create"
        IBuild build = aBuild(
                project: 'backend',
                branch: 'hotfix',
                buildNumber: 1
        )

        when:
        ResponseEntity<IBuild> responseEntity = restTemplate.postForEntity(CREATE_URL, build, IBuild)

        then:
        responseEntity.statusCode == HttpStatus.OK

        and:
        responseEntity.getBody().id
    }

    // TC4 (task data-contract), updated by task store-data: the data is stored now
    def "A build created with data reads back with that data"() {
        given:
        Map build = [project: 'backend', branch: 'next', buildNumber: 4001, data: [a: 1]]

        when:
        ResponseEntity<Map> created = restTemplate.postForEntity("${baseUrl()}/builds/create", build, Map)
        ResponseEntity<Map> read = restTemplate.getForEntity("${baseUrl()}/builds/${created.body.id}", Map)

        then:
        created.statusCode == HttpStatus.OK
        read.statusCode == HttpStatus.OK
        read.body.id == created.body.id

        and: 'the data sent is stored and returned'
        read.body.data == [a: 1]
    }

    // TC5 (task data-contract)
    def "merge-data answers 404 not-found for an unknown build, and 200 with the unchanged build for a known one"() {
        given:
        String url = "${baseUrl()}/builds/merge-data"
        Map data = [a: 1]

        when:
        ResponseEntity<Map> unknown = restTemplate.postForEntity("${url}/-1", data, Map)
        ResponseEntity<Map> before = restTemplate.getForEntity("${baseUrl()}/builds/1", Map)
        ResponseEntity<Map> merged = restTemplate.postForEntity("${url}/1", data, Map)

        then:
        unknown.statusCode == HttpStatus.NOT_FOUND
        unknown.body.key == 'not-found'

        and:
        merged.statusCode == HttpStatus.OK
        merged.body == before.body
        merged.body.id == 1
    }

    // TC6 (task data-contract)
    def "Search ignores a data filter and returns the usual page, builds with data {}"() {
        given:
        String searchUrl = "${baseUrl()}/builds/search"

        when:
        ResponseEntity<Map> usual = restTemplate.postForEntity(searchUrl, [project: 'backend', pageSize: 100], Map)
        ResponseEntity<Map> filtered = restTemplate.postForEntity(searchUrl,
                [project: 'backend', pageSize: 100, data: [qa: 'passed', git: [branch: 'main']]], Map)

        then:
        usual.statusCode == HttpStatus.OK
        filtered.statusCode == HttpStatus.OK
        !usual.body.data.isEmpty()

        and: 'the same page as without the filter'
        filtered.body.totalElements == usual.body.totalElements
        filtered.body.data*.id == usual.body.data*.id

        and: 'each build comes with data {}'
        filtered.body.data.every { it.data == [:] }
    }
}
