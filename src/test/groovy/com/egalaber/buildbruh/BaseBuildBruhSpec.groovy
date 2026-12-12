package com.egalaber.buildbruh

import com.egalaber.buildbruh.dsl.AbstractBuildBruhSpec
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.context.ImportTestcontainers
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.context.TestExecutionListeners
import org.springframework.transaction.annotation.Transactional

/**
 * Created by Josip.Mihelko @ Gmail
 */
@ImportTestcontainers(TestDatabase)
@SpringBootTest
@ContextConfiguration
@Transactional
@TestExecutionListeners(listeners = [TestTeamListener, AsyncWorkListener], mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS)
abstract class BaseBuildBruhSpec extends AbstractBuildBruhSpec implements SpecState {

    /**
     * The id of the Team test-team, the owner of the core rows: {@link SpecState#testTeam()} declares it first in
     * every {@code buildBruhState()}, and ids restart before each test. {@link TestTeamListener} puts that Team into
     * the security context before the test's transaction begins, as core code needs one. The declared state is
     * stored in {@code setup()}, after the listener: the listener only builds the Team in memory and never reads its row.
     */
    public static final long TEST_TEAM_ID = 1L
}
