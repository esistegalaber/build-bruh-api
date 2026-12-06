package com.egalaber.buildbruh.api

import com.egalaber.buildbruh.api.BaseRestSpec
import groovy.json.JsonSlurper
import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.jdbc.core.JdbcTemplate

/**
 * A change based on a stale read is refused with 409, and the version used for that stays out of the API.
 */
class OptimisticLockingSpec extends BaseRestSpec {

    @Autowired
    JdbcTemplate jdbcTemplate

    ExecutorService executor

    /** The counter of backend/main at 10, a build, and a deployment of it on testserver. */
    @Override
    Closure dbState() {
        return credentials({
            build('backend', 'main', 1)
            buildNumber('backend', 'main', 10)
            server 'testserver'
            deployment('testserver') {
                builds 'backend/main#1'
            }
        })
    }

    def setup() {
        executor = Executors.newFixedThreadPool(2)
    }

    def cleanup() {
        executor.shutdownNow()
        jdbcTemplate.execute('drop trigger if exists slow_build_number_update on build_number')
        jdbcTemplate.execute('drop function if exists slow_build_number_update()')
    }

    // TC2
    def "Two concurrent next build numbers: one answers 200, the other 409 conflict, and the counter went up by exactly one"() {
        given: 'the counter of backend/main is at 10'
        String nextUrl = "${baseUrl()}/build-numbers/next"
        String currentUrl = "${baseUrl()}/build-numbers/current/backend/main"
        assert restTemplate.getForEntity(currentUrl, Map).body.number == 10

        and: 'an update of a build number takes 2 seconds in the database, so the second request reads before the first one has saved'
        jdbcTemplate.execute('''
                create function slow_build_number_update() returns trigger as $$
                begin
                    perform pg_sleep(2);
                    return new;
                end
                $$ language plpgsql''')
        jdbcTemplate.execute('''
                create trigger slow_build_number_update before update on build_number
                for each row execute function slow_build_number_update()''')

        when: 'the first request has read the counter and is saving it'
        Future<ResponseEntity<Map>> first = executor.submit({
            restTemplate.postForEntity(nextUrl, [project: 'backend', branch: 'main'], Map)
        } as Callable<ResponseEntity<Map>>)
        awaitSavingInDatabase()

        and: 'the second request reads the counter, then saves after the first one'
        Future<ResponseEntity<Map>> second = executor.submit({
            restTemplate.postForEntity(nextUrl, [project: 'backend', branch: 'main'], Map)
        } as Callable<ResponseEntity<Map>>)
        List<ResponseEntity<Map>> responses = [first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS)]

        then: 'one wins and one loses'
        responses*.statusCode*.value().sort() == [200, 409]

        and: 'the loser is told with key conflict'
        responses.find { it.statusCode == HttpStatus.CONFLICT }.body.key == 'conflict'

        and: 'the other write is kept: the counter went up by exactly one'
        responses.find { it.statusCode == HttpStatus.OK }.body.number == 11
        restTemplate.getForEntity(currentUrl, Map).body.number == 11
    }

    // TC4 (guard)
    def "A build, a deployment and a build number read through the API have no version field"() {
        when:
        String build = restTemplate.getForEntity("${baseUrl()}/builds/${written.build('test-team', 'backend', 'main', 1).id}", String).body
        String deployment = restTemplate.getForEntity("${baseUrl()}/deployments/testserver", String).body
        String buildNumber = restTemplate.getForEntity("${baseUrl()}/build-numbers/current/backend/main", String).body

        then: 'the responses are the data asked for'
        new JsonSlurper().parseText(build).id == written.build('test-team', 'backend', 'main', 1).id
        !new JsonSlurper().parseText(deployment).builds.isEmpty()
        new JsonSlurper().parseText(buildNumber).number == 10

        and: 'none has a version, at any depth (the free-form data is the caller\'s own)'
        [build, deployment, buildNumber].collect { keysOutsideData(new JsonSlurper().parseText(it)) }.every { !it.contains('version') }
    }

    /** Waits until a statement of the database sleeps in the trigger: the request that runs it has read what it saves. */
    private void awaitSavingInDatabase() {
        long deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            Integer sleeping = jdbcTemplate.queryForObject(
                    "select count(*) from pg_stat_activity where wait_event = 'PgSleep' and datname = current_database()", Integer)
            if (sleeping > 0) {
                return
            }
            Thread.sleep(20)
        }
        throw new IllegalStateException('No request is saving a build number after 15 seconds')
    }

    /** Every key of the JSON, at any depth, except what is inside a "data" property. */
    private static Set<String> keysOutsideData(Object json) {
        Set<String> keys = [] as Set
        if (json instanceof Map) {
            json.each { String key, Object value ->
                keys << key
                if (key != 'data') {
                    keys.addAll(keysOutsideData(value))
                }
            }
        } else if (json instanceof List) {
            json.each { keys.addAll(keysOutsideData(it)) }
        }
        keys
    }
}
