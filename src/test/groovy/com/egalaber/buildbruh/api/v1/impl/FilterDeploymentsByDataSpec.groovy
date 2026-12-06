package com.egalaber.buildbruh.api.v1.impl

import com.egalaber.buildbruh.api.BaseRestSpec
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

/**
 * Searching deployments filters by the JSON {@code data} a deployment contains (task filter-deployments-by-data).
 */
class FilterDeploymentsByDataSpec extends BaseRestSpec {

    /** A build, and two deployments of it without data. */
    @Override
    Closure dbState() {
        return credentials({
            build('backend', 'base', 1)
            server 'base-server'
            2.times {
                deployment('base-server') {
                    builds 'backend/base#1'
                }
            }
        })
    }

    // TC1
    def "A search with data {triggered-by: release} returns only the deployment whose data contains it"() {
        given: 'three deployments: one with the data (and more), one with other data, one without'
        long release = deploy('data-a', ['triggered-by': 'release', git: [sha: 'a1']])
        deploy('data-a', ['triggered-by': 'nightly'])
        deploy('data-a', [:])

        when:
        ResponseEntity<Map> found = search([data: ['triggered-by': 'release']])

        then:
        found.statusCode == HttpStatus.OK
        found.body.data*.id == [release]
        found.body.totalElements == 1
    }

    // TC2
    def "A search with a nested data filter {git: {sha: a1}} returns only the deployment that contains it at that depth"() {
        given:
        long withSha = deploy('data-a', ['triggered-by': 'release', git: [sha: 'a1', branch: 'main'], ok: true])
        deploy('data-a', ['triggered-by': 'release', git: [sha: 'b2']])
        deploy('data-a', [sha: 'a1'])
        deploy('data-a', [:])

        when:
        ResponseEntity<Map> found = search([data: [git: [sha: 'a1']]])

        then:
        found.statusCode == HttpStatus.OK
        found.body.data*.id == [withSha]
        found.body.totalElements == 1
    }

    // TC3
    def "Data values match exactly, with their types, and an array matches when it contains the elements: #label"() {
        given: 'a deployment with the data, and one with {}, so that a filter that is ignored would return both'
        long withData = deploy('data-a', deploymentData)
        deploy('data-a', [:])

        when:
        ResponseEntity<Map> found = search([data: filter])

        then:
        found.statusCode == HttpStatus.OK
        found.body.data*.id == (matches ? [withData] : [])

        where:
        label                                 | filter                        | deploymentData              | matches
        'a string of other case'              | ['triggered-by': 'Release']   | ['triggered-by': 'release'] | false
        'the string "1" against the number 1' | [n: '1']                      | [n: 1]                      | false
        'an array against a larger array'     | [tags: ['a']]                 | [tags: ['a', 'b']]          | true
    }

    // TC4 (guard)
    def "A search with no data, data null or data {} filters nothing: #label"() {
        given: 'deployments with and without data, besides the declared ones'
        deploy('data-a', ['triggered-by': 'release'])
        deploy('data-a', [:])
        ResponseEntity<Map> everything = restTemplate.postForEntity("${baseUrl()}/deployments/search", [pageSize: 200], Map)

        when:
        ResponseEntity<Map> found = search(extra)

        then: 'the 2 declared deployments and the 2 created ones'
        everything.statusCode == HttpStatus.OK
        everything.body.totalElements == 4

        and:
        found.statusCode == HttpStatus.OK
        found.body.totalElements == everything.body.totalElements
        found.body.data*.id.sort() == everything.body.data*.id.sort()

        where:
        label       | extra
        'no data'   | [:]
        'data null' | [data: null]
        'data {}'   | [data: [:]]
    }

    // TC5
    def "Data combines with serverName, paging and sorting"() {
        given: 'data-a: deployments 1-3 triggered by release and 4 by nightly, and data-b: one triggered by release'
        long a1 = deploy('data-a', ['triggered-by': 'release'])
        long a2 = deploy('data-a', ['triggered-by': 'release'])
        long a3 = deploy('data-a', ['triggered-by': 'release'])
        deploy('data-a', ['triggered-by': 'nightly'])
        long b1 = deploy('data-b', ['triggered-by': 'release'])

        when:
        ResponseEntity<Map> both = search([serverName: 'data-a', data: ['triggered-by': 'release'], pageSize: 100])
        ResponseEntity<Map> firstPage = search([serverName: 'data-a', data: ['triggered-by': 'release'], pageSize: 2])
        ResponseEntity<Map> secondPage = search([serverName: 'data-a', data: ['triggered-by': 'release'], pageSize: 2, page: 1])
        ResponseEntity<Map> ascending = search([serverName: 'data-a', data: ['triggered-by': 'release'], pageSize: 2, sortDirection: 'ASC'])
        ResponseEntity<Map> otherServer = search([serverName: 'data-b', data: ['triggered-by': 'release']])

        then: 'only the deployments on data-a triggered by release, latest first, the one on data-b left out'
        both.statusCode == HttpStatus.OK
        both.body.data*.id == [a3, a2, a1]
        both.body.totalElements == 3

        and: 'the page size and the page apply to the filtered deployments'
        firstPage.body.data*.id == [a3, a2]
        firstPage.body.totalElements == 3
        secondPage.body.data*.id == [a1]

        and: 'so does the sort direction'
        ascending.body.data*.id == [a1, a2]

        and: 'the other server returns its own matching deployment'
        otherServer.body.data*.id == [b1]
    }

    /** Records a deployment of build 1 on the server (created on the fly) with {@code data}, and returns its id. */
    private long deploy(String serverName, Map data) {
        ResponseEntity<Map> created = restTemplate.postForEntity("${baseUrl()}/deployments",
                [serverName: serverName, builds: [[id: written.build('test-team', 'backend', 'base', 1).id]], data: data], Map)
        assert created.statusCode == HttpStatus.OK
        (created.body.id as Number).longValue()
    }

    /** Searches deployments with the criteria; unless the page size is given, one big page. */
    private ResponseEntity<Map> search(Map criteria) {
        restTemplate.postForEntity("${baseUrl()}/deployments/search", [pageSize: 100] + criteria, Map)
    }
}
