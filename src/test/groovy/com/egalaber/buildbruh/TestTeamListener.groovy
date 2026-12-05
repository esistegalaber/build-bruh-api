package com.egalaber.buildbruh

import com.egalaber.buildbruh.auth.TeamAuthentication
import com.egalaber.buildbruh.auth.domain.Team
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.test.context.TestContext
import org.springframework.test.context.support.AbstractTestExecutionListener
import org.springframework.test.context.transaction.TransactionalTestExecutionListener

/**
 * Puts test-team into the security context before each test, and clears it after.
 * <p>
 * It runs before {@link TransactionalTestExecutionListener} begins the test's transaction: Hibernate binds a session's
 * tenant when it opens it, and the transaction opens the session, so a Team put into the context later (in a
 * {@code setup}) would be too late.
 */
class TestTeamListener extends AbstractTestExecutionListener {

    @Override
    int getOrder() {
        new TransactionalTestExecutionListener().order - 1
    }

    @Override
    void beforeTestMethod(TestContext testContext) {
        Team team = new Team()
        team.id = BaseBuildBruhSpec.TEST_TEAM_ID
        team.login = 'test-team'
        SecurityContextHolder.context.authentication = new TeamAuthentication(team, null)
    }

    @Override
    void afterTestMethod(TestContext testContext) {
        SecurityContextHolder.clearContext()
    }
}
