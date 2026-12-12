package com.egalaber.buildbruh.api.v1.impl

import com.egalaber.buildbruh.api.BaseRestSpec
import groovy.json.JsonOutput
import groovy.transform.TypeChecked
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

/**
 * The JSON {@code data} of builds, deployments and build templates is stored and comes back as sent (task store-data).
 */
class StoredDataSpec extends BaseRestSpec {

    @Override
    @TypeChecked
    void buildBruhState() {
        testTeam().build('backend', 'main', 1)
        otherTeam()
    }

    private Long declaredBuildId() {
        buildId('test-team', 'backend', 'main', 1)
    }

    /** The limit of the serialized JSON of one {@code data}: 64 KiB. */
    private static final int LIMIT = 64 * 1024

    /** The data of a CI step, with nesting, a number, a boolean and an array. */
    private static final Map CI_DATA = [git: [sha: '3f2c1ab'], tests: [passed: 120], ok: true, tags: ['a', 'b']]

    /** A JSON object whose compact serialization is exactly {@code bytes} long: {"pad":"xxx…"} has 10 characters around the padding. */
    private static Map dataOfSize(int bytes) {
        Map data = [pad: 'x' * (bytes - 10)]
        assert JsonOutput.toJson(data).bytes.length == bytes
        data
    }

    // TC1
    def "A build created with data reads back with the same JSON, types included"() {
        given:
        Map build = [project: 'backend', branch: 'data-store', buildNumber: 1, data: CI_DATA]

        when:
        ResponseEntity<Map> created = restTemplate.postForEntity("${baseUrl()}/builds/create", build, Map)
        ResponseEntity<Map> read = restTemplate.getForEntity("${baseUrl()}/builds/${created.body.id}", Map)

        then:
        created.statusCode == HttpStatus.OK
        read.statusCode == HttpStatus.OK
        read.body.id == created.body.id

        and: 'the same JSON comes back'
        read.body.data == CI_DATA

        and: 'with its types: numbers, booleans, strings and arrays stay what they were'
        read.body.data.tests.passed instanceof Number
        read.body.data.ok instanceof Boolean
        read.body.data.git.sha instanceof String
        read.body.data.tags instanceof List
    }

    // TC2
    def "A deployment recorded with nested data reads back with the same data"() {
        given:
        Map data = [triggeredBy: 'ci', git: [sha: '3f2c1ab', branch: 'main'], qa: [passed: true, runs: [1, 2, 3]], ratio: 0.5]
        Map deployment = [serverName: 'data-server', builds: [[id: declaredBuildId()]], data: data]

        when:
        ResponseEntity<Map> created = restTemplate.postForEntity("${baseUrl()}/deployments", deployment, Map)
        ResponseEntity<Map> read = restTemplate.getForEntity("${baseUrl()}/deployments/data-server", Map)

        then:
        created.statusCode == HttpStatus.OK
        read.statusCode == HttpStatus.OK
        read.body.id == created.body.id

        and:
        read.body.data == data
    }

    // TC3
    def "A build set saved with data in its templates returns the templates with the same data"() {
        given:
        Map backendData = [qa: 'passed', git: [branch: 'main', sha: '3f2c1ab'], tags: ['a', 'b'], retries: 3]
        Map frontendData = [ok: true, tests: [passed: 120]]
        Map buildSet = [name: 'with-data', buildTemplates: [
                [project: 'backend', branch: 'main', buildNumber: 7, data: backendData],
                [project: 'frontend', branch: 'main', data: frontendData]]]

        when:
        ResponseEntity<Map> saved = restTemplate.postForEntity("${baseUrl()}/build-sets", buildSet, Map)
        ResponseEntity<Map> read = restTemplate.getForEntity("${baseUrl()}/build-sets/with-data", Map)

        then:
        saved.statusCode == HttpStatus.OK
        read.statusCode == HttpStatus.OK
        read.body.buildTemplates*.project.sort() == ['backend', 'frontend']

        and: 'each template has the data it was saved with'
        read.body.buildTemplates.collectEntries { [(it.project): it.data] } == [backend: backendData, frontend: frontendData]
    }

    // TC4
    def "Searching builds and resolving a build set return each build with its stored data"() {
        given: 'builds on a branch of their own, with data'
        Map backend1 = [a: 1]
        Map backend2 = [b: [1, 2]]
        Map frontend1 = [c: [d: true]]
        Map frontend2 = [e: 'x']
        [['backend', 1, backend1], ['backend', 2, backend2], ['frontend', 1, frontend1], ['frontend', 2, frontend2]].each {
            String project, int number, Map data ->
                assert restTemplate.postForEntity("${baseUrl()}/builds/create",
                        [project: project, branch: 'data-set', buildNumber: number, data: data], Map).statusCode == HttpStatus.OK
        }

        and: 'a build set: backend pinned to build 1, frontend the latest build of the branch'
        Map buildSet = [name: 'data-set', buildTemplates: [
                [project: 'backend', branch: 'data-set', buildNumber: 1],
                [project: 'frontend', branch: 'data-set']]]
        assert restTemplate.postForEntity("${baseUrl()}/build-sets", buildSet, Map).statusCode == HttpStatus.OK

        when:
        ResponseEntity<Map> found = restTemplate.postForEntity("${baseUrl()}/builds/search",
                [project: 'backend', branch: 'data-set', pageSize: 100], Map)
        ResponseEntity<Map> resolved = restTemplate.getForEntity("${baseUrl()}/build-sets/of/data-set", Map)

        then:
        found.statusCode == HttpStatus.OK
        resolved.statusCode == HttpStatus.OK

        and: 'the search finds both backend builds, each with its data'
        found.body.data.collectEntries { [(it.buildNumber): it.data] } == [1: backend1, 2: backend2]

        and: 'the build set resolves to backend 1 and frontend 2, each with its data'
        resolved.body.builds.collectEntries { project, build -> [(project): [build.buildNumber, build.data]] } ==
                [backend: [1, backend1], frontend: [2, frontend2]]
    }

    // TC5
    def "A build created without data, or with data null, has data {}"() {
        given:
        Map without = [project: 'backend', branch: 'data-store', buildNumber: 1]
        Map withNull = [project: 'backend', branch: 'data-store', buildNumber: 2, data: null]

        when:
        ResponseEntity<Map> createdWithout = restTemplate.postForEntity("${baseUrl()}/builds/create", without, Map)
        ResponseEntity<Map> createdWithNull = restTemplate.postForEntity("${baseUrl()}/builds/create", withNull, Map)
        ResponseEntity<Map> readWithout = restTemplate.getForEntity("${baseUrl()}/builds/${createdWithout.body.id}", Map)
        ResponseEntity<Map> readWithNull = restTemplate.getForEntity("${baseUrl()}/builds/${createdWithNull.body.id}", Map)

        then:
        createdWithout.statusCode == HttpStatus.OK
        createdWithNull.statusCode == HttpStatus.OK
        readWithout.statusCode == HttpStatus.OK
        readWithNull.statusCode == HttpStatus.OK

        and:
        readWithout.body.data == [:]
        readWithNull.body.data == [:]
    }

    // TC6
    def "A #kind with data over 64 KiB is refused with 400 invalid-request, naming 64 KiB"() {
        when:
        ResponseEntity<Map> response = send(kind, dataOfSize(LIMIT + 1))

        then:
        response.statusCode == HttpStatus.BAD_REQUEST
        response.body.key == 'invalid-request'
        response.body.message.contains('64 KiB')

        where:
        kind << ['build', 'deployment', 'build set']
    }

    // TC6
    def "A build with data of exactly 64 KiB is accepted, and reads back with that data"() {
        given:
        Map data = dataOfSize(LIMIT)

        when:
        ResponseEntity<Map> created = send('build', data)
        ResponseEntity<Map> read = restTemplate.getForEntity("${baseUrl()}/builds/${created.body.id}", Map)

        then:
        created.statusCode == HttpStatus.OK
        read.statusCode == HttpStatus.OK

        and: 'the 64 KiB come back unchanged (a summary, not the 64 KiB, goes into a failure message)'
        String comparison = read.body.data == data ? 'same' : "differs: ${read.body.data.keySet()}, pad of ${read.body.data.pad?.length()} characters"
        comparison == 'same'
    }

    /** Sends a build, a deployment or a build set (with a template) carrying {@code data}. */
    private ResponseEntity<Map> send(String kind, Map data) {
        switch (kind) {
            case 'build':
                return restTemplate.postForEntity("${baseUrl()}/builds/create",
                        [project: 'backend', branch: 'data-store', buildNumber: 1, data: data], Map)
            case 'deployment':
                return restTemplate.postForEntity("${baseUrl()}/deployments",
                        [serverName: 'data-server', builds: [[id: declaredBuildId()]], data: data], Map)
            case 'build set':
                return restTemplate.postForEntity("${baseUrl()}/build-sets",
                        [name: 'big-data', buildTemplates: [[project: 'backend', branch: 'main', data: data]]], Map)
            default:
                throw new IllegalArgumentException(kind)
        }
    }
}
