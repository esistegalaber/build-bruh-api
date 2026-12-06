package com.egalaber.buildbruh.api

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
 * A merge that loses to a concurrent change of the same build answers 409 conflict, and nothing of it is stored
 * (task merge-data). A concurrent change is forced by a trigger that makes the update of one build take 2 seconds in
 * the database, so another request reads the build before that change has been saved.
 */
class MergeDataConflictSpec extends BaseRestSpec {

    @Autowired
    JdbcTemplate jdbcTemplate

    ExecutorService executor

    def setup() {
        executor = Executors.newFixedThreadPool(2)
    }

    def cleanup() {
        executor.shutdownNow()
        jdbcTemplate.execute('drop trigger if exists slow_build_update on build')
        jdbcTemplate.execute('drop function if exists slow_build_update()')
    }

    // TC8
    def "A build merge that loses to a concurrent merge into the same build answers 409 conflict, and the other change is kept"() {
        given:
        Map build = restTemplate.postForEntity("${baseUrl()}/builds/create",
                [project: 'backend', branch: 'merge-conflict', buildNumber: 1, data: [keep: 1]], Map).body
        String mergeUrl = "${baseUrl()}/builds/merge-data/${build.id}"
        makeUpdateOfBuildSlow(build.id as long)

        when: 'the first merge has read the build and is saving it'
        Future<ResponseEntity<Map>> first = executor.submit({
            restTemplate.postForEntity(mergeUrl, [first: 1], Map)
        } as Callable<ResponseEntity<Map>>)
        awaitSavingInDatabase()

        and: 'the second merge reads the build, then saves after the first one'
        Future<ResponseEntity<Map>> second = executor.submit({
            restTemplate.postForEntity(mergeUrl, [second: 2], Map)
        } as Callable<ResponseEntity<Map>>)
        ResponseEntity<Map> firstResponse = first.get(30, TimeUnit.SECONDS)
        ResponseEntity<Map> secondResponse = second.get(30, TimeUnit.SECONDS)
        ResponseEntity<Map> read = restTemplate.getForEntity("${baseUrl()}/builds/${build.id}", Map)

        then: 'the first wins'
        firstResponse.statusCode == HttpStatus.OK

        and: 'the second is told with key conflict'
        secondResponse.statusCode == HttpStatus.CONFLICT
        secondResponse.body.key == 'conflict'

        and: 'the change of the first is kept, nothing of the second is stored'
        read.body.data == [keep: 1, first: 1]
    }

    // TC8
    def "A deployment merge that loses to a concurrent merge into one of its builds answers 409 conflict, and none of its builds changed"() {
        given: 'a deployment of two builds'
        Map buildA = restTemplate.postForEntity("${baseUrl()}/builds/create",
                [project: 'backend', branch: 'merge-conflict', buildNumber: 2, data: [a: 1]], Map).body
        Map buildB = restTemplate.postForEntity("${baseUrl()}/builds/create",
                [project: 'frontend', branch: 'merge-conflict', buildNumber: 2, data: [b: 2]], Map).body
        Map deployment = restTemplate.postForEntity("${baseUrl()}/deployments",
                [serverName: 'conflict-server', builds: [[id: buildA.id], [id: buildB.id]]], Map).body
        assert deployment.id
        makeUpdateOfBuildSlow(buildB.id as long)

        when: 'a merge into the second build has read it and is saving it'
        Future<ResponseEntity<Map>> single = executor.submit({
            restTemplate.postForEntity("${baseUrl()}/builds/merge-data/${buildB.id}", [single: 1], Map)
        } as Callable<ResponseEntity<Map>>)
        awaitSavingInDatabase()

        and: 'a merge into the deployment reads both builds, then saves after that one'
        Future<ResponseEntity<Map>> whole = executor.submit({
            restTemplate.postForEntity("${baseUrl()}/deployments/merge-data-to-builds/${deployment.id}", [whole: 2], Map)
        } as Callable<ResponseEntity<Map>>)
        ResponseEntity<Map> singleResponse = single.get(30, TimeUnit.SECONDS)
        ResponseEntity<Map> wholeResponse = whole.get(30, TimeUnit.SECONDS)
        Map readA = restTemplate.getForEntity("${baseUrl()}/builds/${buildA.id}", Map).body
        Map readB = restTemplate.getForEntity("${baseUrl()}/builds/${buildB.id}", Map).body

        then:
        singleResponse.statusCode == HttpStatus.OK
        wholeResponse.statusCode == HttpStatus.CONFLICT
        wholeResponse.body.key == 'conflict'

        and: 'the first build has none of the deployment merge, the second only the change that won'
        readA.data == [a: 1]
        readB.data == [b: 2, single: 1]
    }

    /** An update of the build with this id sleeps for 2 seconds in the database; other builds are not slowed. */
    private void makeUpdateOfBuildSlow(long buildId) {
        jdbcTemplate.execute("""
                create function slow_build_update() returns trigger as \$\$
                begin
                    if new.id = ${buildId} then
                        perform pg_sleep(2);
                    end if;
                    return new;
                end
                \$\$ language plpgsql""".toString())
        jdbcTemplate.execute('''
                create trigger slow_build_update before update on build
                for each row execute function slow_build_update()''')
    }

    /**
     * Waits until a statement of the database sleeps in the trigger: the request that runs it has read what it saves.
     * If none does within 10 seconds (the merge saves nothing), the test goes on and fails on what it observes.
     */
    private void awaitSavingInDatabase() {
        long deadline = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < deadline) {
            Integer sleeping = jdbcTemplate.queryForObject(
                    "select count(*) from pg_stat_activity where wait_event = 'PgSleep' and datname = current_database()", Integer)
            if (sleeping > 0) {
                return
            }
            Thread.sleep(20)
        }
    }
}
