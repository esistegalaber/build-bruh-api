package com.egalaber.buildbruh.api.v1.impl

import com.egalaber.buildbruh.api.BaseRestSpec
import groovy.transform.TypeChecked
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

/**
 * Searching builds, and resolving build sets, filter by the JSON {@code data} a build contains (task filter-builds-by-data).
 */
class FilterByDataSpec extends BaseRestSpec {

    /** Three builds without data on a branch of their own. */
    @Override
    @TypeChecked
    void buildBruhState() {
        testTeam()
        (1..3).each { n ->
            build('backend', 'base', n)
        }
        otherTeam()
    }

    // TC1
    def "A search with data {qa: passed} returns only the build whose data contains it"() {
        given: 'three builds: one with the data (and more), one with other data, one without'
        long passed = createBuild('backend', 'data-filter', 1, [qa: 'passed', git: [sha: 'a1']])
        createBuild('backend', 'data-filter', 2, [qa: 'failed'])
        createBuild('backend', 'data-filter', 3, [:])

        when:
        ResponseEntity<Map> found = search([data: [qa: 'passed']])

        then:
        found.statusCode == HttpStatus.OK
        found.body.data*.id == [passed]
        found.body.totalElements == 1
    }

    // TC2
    def "A search with a nested data filter {git: {sha: a1}} returns only the build that contains it at that depth"() {
        given:
        long withSha = createBuild('backend', 'data-filter', 1, [qa: 'passed', git: [sha: 'a1', branch: 'main'], ok: true])
        createBuild('backend', 'data-filter', 2, [qa: 'passed', git: [sha: 'b2']])
        createBuild('backend', 'data-filter', 3, [sha: 'a1'])
        createBuild('backend', 'data-filter', 4, [:])

        when:
        ResponseEntity<Map> found = search([data: [git: [sha: 'a1']]])

        then:
        found.statusCode == HttpStatus.OK
        found.body.data*.id == [withSha]
        found.body.totalElements == 1
    }

    // TC3
    def "Data values match exactly, with their types, and an array matches when it contains the elements: #label"() {
        given: 'a build with the data, and one with {}, so that a filter that is ignored would return both'
        long withData = createBuild('backend', 'data-exact', 1, buildData)
        createBuild('backend', 'data-exact', 2, [:])

        when:
        ResponseEntity<Map> found = search([data: filter])

        then:
        found.statusCode == HttpStatus.OK
        found.body.data*.id == (matches ? [withData] : [])

        where:
        label                                | filter         | buildData          | matches
        'a string of other case'             | [qa: 'Passed'] | [qa: 'passed']     | false
        'the string "1" against the number 1' | [n: '1']       | [n: 1]             | false
        'an array against a larger array'    | [tags: ['a']]  | [tags: ['a', 'b']] | true
    }

    // TC4 (guard)
    def "A search with no data, data null or data {} filters nothing: #label"() {
        given: 'builds with and without data, besides the declared ones'
        createBuild('backend', 'data-none', 1, [qa: 'passed'])
        createBuild('backend', 'data-none', 2, [:])
        Map all = [pageSize: 200]
        ResponseEntity<Map> everything = restTemplate.postForEntity("${baseUrl()}/builds/search", all, Map)

        when:
        ResponseEntity<Map> found = search(extra)

        then:
        everything.statusCode == HttpStatus.OK
        everything.body.totalElements == 5

        and:
        found.statusCode == HttpStatus.OK
        found.body.totalElements == everything.body.totalElements
        found.body.data*.id.sort() == everything.body.data*.id.sort()

        where:
        label         | extra
        'no data'     | [:]
        'data null'   | [data: null]
        'data {}'     | [data: [:]]
    }

    // TC5
    def "Data combines with project, build numbers, paging and sorting"() {
        given: 'backend builds 1-3 with qa passed and 4 with qa failed, and a frontend build with qa passed'
        long backend1 = createBuild('backend', 'data-combine', 1, [qa: 'passed'])
        long backend2 = createBuild('backend', 'data-combine', 2, [qa: 'passed'])
        long backend3 = createBuild('backend', 'data-combine', 3, [qa: 'passed'])
        createBuild('backend', 'data-combine', 4, [qa: 'failed'])
        createBuild('frontend', 'data-combine', 1, [qa: 'passed'])

        when:
        ResponseEntity<Map> both = search([project: 'backend', data: [qa: 'passed'], pageSize: 100])
        ResponseEntity<Map> firstPage = search([project: 'backend', data: [qa: 'passed'], pageSize: 2])
        ResponseEntity<Map> secondPage = search([project: 'backend', data: [qa: 'passed'], pageSize: 2, page: 1])
        ResponseEntity<Map> ascending = search([project: 'backend', data: [qa: 'passed'], pageSize: 2, sortDirection: 'ASC'])
        ResponseEntity<Map> bounded = search([project: 'backend', data: [qa: 'passed'], minBuildNumber: 1, pageSize: 100])

        then: 'only the backend builds with qa passed, latest first'
        both.statusCode == HttpStatus.OK
        both.body.data*.id == [backend3, backend2, backend1]
        both.body.totalElements == 3

        and: 'the page size and the page apply to the filtered builds'
        firstPage.body.data*.id == [backend3, backend2]
        firstPage.body.totalElements == 3
        secondPage.body.data*.id == [backend1]

        and: 'so does the sort direction'
        ascending.body.data*.id == [backend1, backend2]

        and: 'and the build number bounds'
        bounded.body.data*.id == [backend3, backend2]
    }

    // TC6
    def "A build set picks per template the latest, or the pinned, build whose data contains the template's data"() {
        given: 'backend: build 1 passed QA, the newer build 2 has no data'
        long backendPassed = createBuild('backend', 'data-set', 1, [qa: 'passed', git: [sha: 'a1']])
        createBuild('backend', 'data-set', 2, [:])

        and: 'frontend: no build has passed QA'
        createBuild('frontend', 'data-set', 1, [qa: 'failed'])
        createBuild('frontend', 'data-set', 2, [:])

        and: 'backoffice: build 1 passed QA, build 2 failed'
        createBuild('backoffice', 'data-set', 1, [qa: 'passed'])
        createBuild('backoffice', 'data-set', 2, [qa: 'failed'])

        and: 'a build set: backend and frontend want the latest build with qa passed, backoffice pins build 2 with qa passed'
        Map buildSet = [name: 'data-set', buildTemplates: [
                [project: 'backend', branch: 'data-set', data: [qa: 'passed']],
                [project: 'frontend', branch: 'data-set', data: [qa: 'passed']],
                [project: 'backoffice', branch: 'data-set', buildNumber: 2, data: [qa: 'passed']]]]
        assert restTemplate.postForEntity("${baseUrl()}/build-sets", buildSet, Map).statusCode == HttpStatus.OK

        when:
        ResponseEntity<Map> resolved = restTemplate.getForEntity("${baseUrl()}/build-sets/of/data-set", Map)

        then:
        resolved.statusCode == HttpStatus.OK

        and: 'the older matching backend build, not the newer one'
        resolved.body.builds.backend.id == backendPassed
        resolved.body.builds.backend.buildNumber == 1

        and: 'no matching build means no build for that project, also for a pinned number'
        resolved.body.builds.keySet() == ['backend'] as Set
    }

    /** Creates a build (its project and branch on the fly) with {@code data}, and returns its id. */
    private long createBuild(String project, String branch, long buildNumber, Map data) {
        ResponseEntity<Map> created = restTemplate.postForEntity("${baseUrl()}/builds/create",
                [project: project, branch: branch, buildNumber: buildNumber, data: data], Map)
        assert created.statusCode == HttpStatus.OK
        (created.body.id as Number).longValue()
    }

    /** Searches builds with the criteria; unless the page size is given, one big page. */
    private ResponseEntity<Map> search(Map criteria) {
        restTemplate.postForEntity("${baseUrl()}/builds/search", [pageSize: 100] + criteria, Map)
    }
}
