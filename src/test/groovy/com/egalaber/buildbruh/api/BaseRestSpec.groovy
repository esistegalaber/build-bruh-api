package com.egalaber.buildbruh.api


import com.egalaber.buildbruh.AsyncWorkListener
import com.egalaber.buildbruh.SpecCredentials
import com.egalaber.buildbruh.SpecState
import com.egalaber.buildbruh.TestDatabase
import com.egalaber.buildbruh.dsl.AbstractBuildBruhSpec
import org.springframework.boot.restclient.RestTemplateBuilder
import org.springframework.boot.resttestclient.TestRestTemplate
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.boot.testcontainers.context.ImportTestcontainers
import org.springframework.test.context.TestExecutionListeners

/**
 * Created by Josip.Mihelko @ Gmail
 */
@ImportTestcontainers(TestDatabase)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@TestExecutionListeners(listeners = [AsyncWorkListener], mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS)
class BaseRestSpec extends AbstractBuildBruhSpec implements SpecState {
    /** The secret of the token of the Team test-team (declared by default, see {@link SpecState#buildBruhState()}). */
    public static final String TEST_TOKEN_SECRET = SpecCredentials.TEST_TOKEN_SECRET

    /** The secret of the token of the Team other-team (declared by default, see {@link SpecState#buildBruhState()}). */
    public static final String OTHER_TEAM_TOKEN_SECRET = SpecCredentials.OTHER_TEAM_TOKEN_SECRET

    /** Sends the test token as {@code Authorization: Bearer} with every request; {@link #anonymous()} sends none. */
    TestRestTemplate restTemplate = clientWithToken(TEST_TOKEN_SECRET)
    @LocalServerPort
    Integer port

    /** A client that sends other-team's token with every request. */
    protected static TestRestTemplate otherTeamClient() {
        clientWithToken(OTHER_TEAM_TOKEN_SECRET)
    }

    /** A client that sends no credential on its own. */
    protected static TestRestTemplate anonymous() {
        new TestRestTemplate()
    }

    private static TestRestTemplate clientWithToken(String secret) {
        new TestRestTemplate(new RestTemplateBuilder().defaultHeader('Authorization', 'Bearer ' + secret))
    }

    protected String baseUrl() {
        return "http://localhost:" + port + "/api/v1"
    }
}
