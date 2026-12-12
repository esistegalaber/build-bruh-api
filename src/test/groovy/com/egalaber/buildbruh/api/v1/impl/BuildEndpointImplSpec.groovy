package com.egalaber.buildbruh.api.v1.impl

import static com.egalaber.buildbruh.api.model.ApiModels.*

import com.egalaber.buildbruh.api.BaseRestSpec
import com.egalaber.buildbruh.api.model.IBuild
import com.egalaber.buildbruh.api.model.IBuildSearch
import com.egalaber.buildbruh.api.model.IBuildSearchResult
import groovy.transform.TypeChecked
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

class BuildEndpointImplSpec extends BaseRestSpec {

    @Override
    @TypeChecked
    void buildBruhState() {
        testTeam()
        (1..3).each { n ->
            build('backend', 'main', n)
        }
        otherTeam()
    }

    private Long firstBuildId() {
        buildId('test-team', 'backend', 'main', 1)
    }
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
        Long buildId = firstBuildId()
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

    // TC4 (task merge-data), replaces TC5 of task data-contract
    def "merge-data answers 404 not-found for an unknown build and for a build of another Team, and changes nothing"() {
        given:
        String url = "${baseUrl()}/builds/merge-data"
        Map data = [a: 1]

        when:
        ResponseEntity<Map> unknown = restTemplate.postForEntity("${url}/-1", data, Map)
        ResponseEntity<Map> ofAnotherTeam = otherTeamClient().postForEntity("${url}/${firstBuildId()}", data, Map)
        ResponseEntity<Map> read = restTemplate.getForEntity("${baseUrl()}/builds/${firstBuildId()}", Map)

        then:
        unknown.statusCode == HttpStatus.NOT_FOUND
        unknown.body.key == 'not-found'

        and:
        ofAnotherTeam.statusCode == HttpStatus.NOT_FOUND
        ofAnotherTeam.body.key == 'not-found'

        and: 'the build of test-team has no data of the merge'
        read.body.data == [:]
    }

    // TC1 (task merge-data)
    def "merge-data merges nested objects, overwrites keys sent and keeps the others, in the answer and when read again"() {
        given:
        Map build = [project: 'backend', branch: 'merge-data', buildNumber: 1, data: [qa: 'pending', git: [sha: 'a1'], keep: 1]]
        Map created = restTemplate.postForEntity("${baseUrl()}/builds/create", build, Map).body
        Map expected = [qa: 'passed', git: [sha: 'a1', branch: 'main'], keep: 1]

        when:
        ResponseEntity<Map> merged = restTemplate.postForEntity("${baseUrl()}/builds/merge-data/${created.id}",
                [qa: 'passed', git: [branch: 'main']], Map)
        ResponseEntity<Map> read = restTemplate.getForEntity("${baseUrl()}/builds/${created.id}", Map)

        then:
        merged.statusCode == HttpStatus.OK
        merged.body.id == created.id
        merged.body.data == expected

        and:
        read.statusCode == HttpStatus.OK
        read.body.data == expected
    }

    // TC3 (task merge-data)
    def "merge-data with {} answers 200 and leaves the data as it was"() {
        given:
        Map data = [qa: 'pending', git: [sha: 'a1'], tags: ['a', 'b']]
        Map created = restTemplate.postForEntity("${baseUrl()}/builds/create",
                [project: 'backend', branch: 'merge-data', buildNumber: 2, data: data], Map).body

        when:
        ResponseEntity<Map> merged = restTemplate.postForEntity("${baseUrl()}/builds/merge-data/${created.id}", [:], Map)
        ResponseEntity<Map> read = restTemplate.getForEntity("${baseUrl()}/builds/${created.id}", Map)

        then:
        merged.statusCode == HttpStatus.OK
        merged.body.data == data
        read.body.data == data
    }

    // TC5 (task merge-data)
    def "merge-data that would take the data of a build over 64 KiB answers 400 invalid-request and changes nothing"() {
        given: 'a build whose data is 10 bytes under the limit'
        Map data = [pad: 'x' * (64 * 1024 - 20)]
        Map created = restTemplate.postForEntity("${baseUrl()}/builds/create",
                [project: 'backend', branch: 'merge-data', buildNumber: 3, data: data], Map).body
        assert created.id

        when:
        ResponseEntity<Map> merged = restTemplate.postForEntity("${baseUrl()}/builds/merge-data/${created.id}",
                [more: 'y' * 100], Map)
        ResponseEntity<Map> read = restTemplate.getForEntity("${baseUrl()}/builds/${created.id}", Map)

        then:
        merged.statusCode == HttpStatus.BAD_REQUEST
        merged.body.key == 'invalid-request'
        merged.body.message.contains('64 KiB')

        and: 'the data is as it was (a summary, not the 64 KiB, goes into a failure message)'
        String comparison = read.body.data == data ? 'same' : "differs: ${read.body.data.keySet()}"
        comparison == 'same'
    }

    // TC6 (task data-contract), updated by task filter-builds-by-data: the data filter is applied now
    def "Search with a data filter that no build contains returns an empty page"() {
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

        and: 'no declared build has data that contains the filter, so the page is empty'
        filtered.body.totalElements == 0
        filtered.body.data == []
    }
}
