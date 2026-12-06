package com.egalaber.buildbruh.api


import com.egalaber.buildbruh.AsyncWorkListener
import com.egalaber.buildbruh.SpecCredentials
import com.egalaber.buildbruh.StateListener
import com.egalaber.buildbruh.TestDatabase
import com.egalaber.buildbruh.dsl.WrittenState
import org.springframework.boot.restclient.RestTemplateBuilder
import org.springframework.boot.resttestclient.TestRestTemplate
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.boot.testcontainers.context.ImportTestcontainers
import org.springframework.test.context.TestExecutionListeners
import spock.lang.Specification

/**
 * Created by Josip.Mihelko @ Gmail
 */
@ImportTestcontainers(TestDatabase)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@TestExecutionListeners(listeners = [StateListener, AsyncWorkListener], mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS)
class BaseRestSpec extends Specification {
    /** The secret of the token of the Team test-team (declared by default, see {@link #dbState()}). */
    public static final String TEST_TOKEN_SECRET = SpecCredentials.TEST_TOKEN_SECRET

    /** The secret of the token of the Team other-team (declared by default, see {@link #dbState()}). */
    public static final String OTHER_TEAM_TOKEN_SECRET = SpecCredentials.OTHER_TEAM_TOKEN_SECRET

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

    /** The handles of the rows the spec's {@link #dbState()} wrote before the test ({@link StateListener} sets it). */
    WrittenState written

    /**
     * The database state the spec declares with build-bruh-dsl: what the database holds, committed (so the server sees
     * it), before each test. Override it to add data; the default is the credentials only.
     */
    Closure dbState() {
        return credentials()
    }

    /** The Teams test-team and other-team with their tokens; a block adds data to the Team named after its parameter. */
    protected Closure credentials(Closure testTeam = null, Closure otherTeam = null) {
        return SpecCredentials.declaration(testTeam, otherTeam)
    }

    protected String baseUrl() {
        return "http://localhost:" + port + "/api/v1"
    }
}
