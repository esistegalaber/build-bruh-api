package com.egalaber.buildbruh

import com.egalaber.buildbruh.dsl.WrittenState
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.context.ImportTestcontainers
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.context.TestExecutionListeners
import org.springframework.transaction.annotation.Transactional
import spock.lang.Specification

/**
 * Created by Josip.Mihelko @ Gmail
 */
@ImportTestcontainers(TestDatabase)
@SpringBootTest
@ContextConfiguration
@Transactional
@TestExecutionListeners(listeners = [StateListener, TestTeamListener, AsyncWorkListener], mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS)
abstract class BaseBuildBruhSpec extends Specification {

    /**
     * The id of the Team test-team, the owner of the core rows: it is declared first in every {@link #dbState()}, and ids
     * restart before each test. {@link TestTeamListener} puts that Team into the security context before the test's
     * transaction begins, as core code needs one.
     */
    public static final long TEST_TEAM_ID = 1L

    /** The handles of the rows the spec's {@link #dbState()} wrote before the test ({@link StateListener} sets it). */
    WrittenState written

    /**
     * The database state the spec declares with build-bruh-dsl: what the database holds, committed, before each test.
     * Override it to add data; the default is the credentials only. test-team must stay the first Team.
     */
    Closure dbState() {
        return credentials()
    }

    /** The Teams test-team and other-team with their tokens; a block adds data to the Team named after its parameter. */
    protected Closure credentials(Closure testTeam = null, Closure otherTeam = null) {
        return SpecCredentials.declaration(testTeam, otherTeam)
    }
}
