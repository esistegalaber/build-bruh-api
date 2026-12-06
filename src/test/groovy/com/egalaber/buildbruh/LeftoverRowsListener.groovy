package com.egalaber.buildbruh

import javax.sql.DataSource
import org.springframework.core.Ordered
import org.springframework.test.context.TestContext
import org.springframework.test.context.support.AbstractTestExecutionListener

/**
 * Leaves committed rows behind before each test, as an earlier test would have: a Team and a server of it.
 * It runs before every other listener, so whatever resets the database for the test must remove them.
 */
class LeftoverRowsListener extends AbstractTestExecutionListener {

    @Override
    int getOrder() {
        Ordered.HIGHEST_PRECEDENCE
    }

    @Override
    void beforeTestMethod(TestContext testContext) {
        DataSource dataSource = testContext.applicationContext.getBean(DataSource)
        dataSource.connection.withCloseable { connection ->
            connection.autoCommit = true
            connection.createStatement().withCloseable { statement ->
                statement.execute('''delete from server where name = 'leftover-server';
                        delete from team where login = 'leftover-team';''')
                statement.execute('''insert into team (provider, provider_id, login, avatar_url, created_at)
                        values ('leftover', 9999, 'leftover-team', null, now())''')
                statement.execute('''insert into server (name, team_id)
                        select 'leftover-server', id from team where login = 'leftover-team'''')
            }
        }
    }
}
