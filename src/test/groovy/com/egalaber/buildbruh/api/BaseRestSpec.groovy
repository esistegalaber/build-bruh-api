package com.egalaber.buildbruh.api


import com.egalaber.buildbruh.AsyncWorkListener
import com.egalaber.buildbruh.SequenceResetListener
import com.egalaber.buildbruh.TestDatabase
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
    TestRestTemplate restTemplate = new TestRestTemplate()
    @LocalServerPort
    Integer port

    protected String baseUrl() {
        return "http://localhost:" + port + "/api/v1"
    }
}
