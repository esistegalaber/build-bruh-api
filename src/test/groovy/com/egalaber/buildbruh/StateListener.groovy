package com.egalaber.buildbruh

import com.egalaber.buildbruh.dsl.BuildBruhState
import javax.sql.DataSource
import org.springframework.test.context.TestContext
import org.springframework.test.context.support.AbstractTestExecutionListener
import org.springframework.test.context.transaction.TransactionalTestExecutionListener

/**
 * Gives every test exactly the database state its spec declares with {@code dbState()}, committed.
 * <p>
 * Per test it takes a connection of its own in auto-commit mode, empties the database ({@link BuildBruhState#reset}),
 * writes the declared state ({@link BuildBruhState#write}), hands the written handles to the spec's {@code written}
 * field and closes the connection. So the rows are committed before the test (the REST server sees them) and nothing
 * of earlier tests is left over.
 * <p>
 * It runs before {@link TestTeamListener}, which needs the Team test-team (id {@link BaseBuildBruhSpec#TEST_TEAM_ID})
 * to exist before the test's transaction opens its session.
 */
class StateListener extends AbstractTestExecutionListener {

    @Override
    int getOrder() {
        new TransactionalTestExecutionListener().order - 2
    }

    @Override
    void beforeTestMethod(TestContext testContext) {
        Object spec = testContext.testInstance
        Closure state = spec.dbState()
        DataSource dataSource = testContext.applicationContext.getBean(DataSource)
        dataSource.connection.withCloseable { connection ->
            connection.autoCommit = true
            BuildBruhState.reset(connection)
            spec.written = BuildBruhState.write(connection, state)
        }
    }
}
