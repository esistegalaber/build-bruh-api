package com.egalaber.buildbruh.api

import static com.egalaber.buildbruh.api.model.ApiModels.aBuild
import static com.egalaber.buildbruh.api.model.ApiModels.aBuildLabel

import com.egalaber.buildbruh.api.model.IBuild
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.resttestclient.TestRestTemplate
import org.springframework.jdbc.core.JdbcTemplate

/**
 * The REST specs of the Teams' separate data: a client for each Team's token ({@code restTemplate} is test-team's,
 * {@code other} is other-team's) and the database, to see which Team a row belongs to.
 */
abstract class BaseTeamScopedSpec extends BaseRestSpec {

    /** The ids of the Teams in testdata.sql. */
    public static final long TEST_TEAM_ID = 1L
    public static final long OTHER_TEAM_ID = 2L

    @Autowired
    JdbcTemplate jdbc

    TestRestTemplate other = otherTeam()

    /** Registers a build as the Team of {@code client}; it must succeed. */
    protected IBuild registerBuild(TestRestTemplate client, String project, String branch, long number, Map<String, String> labels = [:]) {
        IBuild created = client.postForEntity("${baseUrl()}/builds/create", aBuild(
                project: project,
                branch: branch,
                buildNumber: number,
                labels: labels.collect { key, value -> aBuildLabel(key: key, value: value) }
        ), IBuild).body
        assert created?.id
        created
    }

    /** Waits for the project and the branch, which a registered build creates in the background. */
    protected void awaitTracked(String project, String branch) {
        long deadline = System.nanoTime() + 10_000_000_000L
        while (System.nanoTime() < deadline) {
            Long found = jdbc.queryForObject('''
                    select count(*) from branch b join project p on p.id = b.project_id
                    where p.name = ? and b.name = ?''', Long, project, branch)
            if (found > 0) {
                return
            }
            Thread.sleep(50)
        }
        throw new AssertionError("The project ${project} and its branch ${branch} were not created within 10 s".toString())
    }
}
