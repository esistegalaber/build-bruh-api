package com.egalaber.buildbruh

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.context.ImportTestcontainers
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.context.TestExecutionListeners
import org.springframework.test.context.jdbc.Sql
import org.springframework.transaction.annotation.Transactional
import spock.lang.Specification

/**
 * Created by Josip.Mihelko @ Gmail
 */
@ImportTestcontainers(TestDatabase)
@SpringBootTest
@ContextConfiguration
@Transactional
@Sql('/testdata.sql')
@TestExecutionListeners(listeners = [TestTeamListener, SequenceResetListener, AsyncWorkListener], mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS)
abstract class BaseBuildBruhSpec extends Specification {

    /**
     * The id of the Team test-team in testdata.sql, the owner of its core rows. {@link TestTeamListener} puts that Team
     * into the security context before the test's transaction begins, as core code needs one.
     */
    public static final long TEST_TEAM_ID = 1L
}
