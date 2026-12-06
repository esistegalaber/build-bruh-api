package com.egalaber.buildbruh.api


import com.egalaber.buildbruh.AsyncWorkListener
import com.egalaber.buildbruh.SequenceResetListener
import com.egalaber.buildbruh.TestDatabase
import com.egalaber.buildbruh.dsl.WrittenState
import org.springframework.boot.restclient.RestTemplateBuilder
import org.springframework.boot.resttestclient.TestRestTemplate
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.boot.testcontainers.context.ImportTestcontainers
import org.springframework.test.context.TestExecutionListeners
import org.springframework.test.context.jdbc.Sql
import spock.lang.Specification

/**
 * Created by Josip.Mihelko @ Gmail
 */
@ImportTestcontainers(TestDatabase)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@Sql('/testdata.sql')
@TestExecutionListeners(listeners = [SequenceResetListener, AsyncWorkListener], mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS)
class BaseRestSpec extends Specification {
    /** The secret of the token in testdata.sql, a token of the Team test-team. */
    public static final String TEST_TOKEN_SECRET = 'bruh_testtokenforspecsonly0000000000000000000'

    /** The secret of the second token in testdata.sql, a token of the Team other-team. */
    public static final String OTHER_TEAM_TOKEN_SECRET = 'bruh_otherteamtokenforspecsonly00000000000000'

    /** Sends the test token as {@code Authorization: Bearer} with every request; {@link #anonymous()} sends none. */
    TestRestTemplate restTemplate = new TestRestTemplate(
            new RestTemplateBuilder().defaultHeader('Authorization', 'Bearer ' + TEST_TOKEN_SECRET))
    @LocalServerPort
    Integer port

    /** A client that sends other-team's token with every request. */
    protected static TestRestTemplate otherTeam() {
        new TestRestTemplate(new RestTemplateBuilder().defaultHeader('Authorization', 'Bearer ' + OTHER_TEAM_TOKEN_SECRET))
    }

    /** A client that sends no credential on its own. */
    protected static TestRestTemplate anonymous() {
        new TestRestTemplate()
    }

    /** The handles of the rows the spec's {@link #dbState()} wrote before the test (stub: nothing sets it yet). */
    WrittenState written

    /** The state the spec declares with build-bruh-dsl (stub: declares nothing yet). */
    Closure dbState() {
        return { }
    }

    protected String baseUrl() {
        return "http://localhost:" + port + "/api/v1"
    }
}
