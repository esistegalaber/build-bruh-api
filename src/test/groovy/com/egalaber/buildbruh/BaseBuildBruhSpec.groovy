package com.egalaber.buildbruh

import com.egalaber.buildbruh.auth.TeamAuthentication
import com.egalaber.buildbruh.auth.domain.Team
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.context.ImportTestcontainers
import org.springframework.security.core.context.SecurityContextHolder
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
@TestExecutionListeners(listeners = [SequenceResetListener, AsyncWorkListener], mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS)
abstract class BaseBuildBruhSpec extends Specification {

    /** The id of the Team test-team in testdata.sql, the owner of its core rows. */
    public static final long TEST_TEAM_ID = 1L

    /** Core code needs a Team in the security context, as a request has one: that of test-team. */
    def setup() {
        Team team = new Team()
        team.id = TEST_TEAM_ID
        team.login = 'test-team'
        SecurityContextHolder.context.authentication = new TeamAuthentication(team, null)
    }

    def cleanup() {
        SecurityContextHolder.clearContext()
    }
}
