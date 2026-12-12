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

    /** The id of the Team test-team, which {@link SpecState#testTeam()} declares first; {@link TestTeamListener} relies on it. */
    public static final long TEST_TEAM_ID = 1L
}
