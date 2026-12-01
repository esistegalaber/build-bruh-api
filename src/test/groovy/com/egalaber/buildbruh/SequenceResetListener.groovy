package com.egalaber.buildbruh

import java.sql.Connection
import javax.sql.DataSource

import org.springframework.jdbc.core.ConnectionCallback
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.TestContext
import org.springframework.test.context.jdbc.SqlScriptsTestExecutionListener
import org.springframework.test.context.support.AbstractTestExecutionListener

/**
 * Sets the identity sequences of every table past its highest id, on PostgreSQL only (issue #53).
 * <p>
 * {@code testdata.sql} inserts rows with explicit ids. MariaDB and MySQL move their auto-increment counter past
 * them; PostgreSQL's identity columns don't, so the next generated id would collide with a row of the test data.
 * Runs right after Spring's {@link SqlScriptsTestExecutionListener} (which runs {@code @Sql}) and is generic: it finds
 * the identity columns in {@code information_schema.columns}, so a new table needs no entry here.
 * Merged into both base specs with {@code @TestExecutionListeners}. On MariaDB and MySQL it does nothing.
 */
class SequenceResetListener extends AbstractTestExecutionListener {

    /** One statement per identity column: the sequence moves to max(id) + 1 (1 for an empty table). */
    static final String RESET_STATEMENTS = '''
            select format('select setval(%L, coalesce((select max(%I) from %I.%I), 0) + 1, false)',
                          pg_get_serial_sequence(format('%I.%I', table_schema, table_name), column_name),
                          column_name, table_schema, table_name)
            from information_schema.columns
            where table_schema = current_schema()
              and is_identity = 'YES'
            '''

    @Override
    int getOrder() {
        // just after the @Sql listener
        new SqlScriptsTestExecutionListener().order + 1
    }

    @Override
    void beforeTestMethod(TestContext testContext) {
        // JdbcTemplate joins the test's transaction when there is one, so it sees the rows @Sql just inserted
        JdbcTemplate jdbc = new JdbcTemplate(testContext.applicationContext.getBean(DataSource))
        boolean postgres = jdbc.execute({ Connection c -> c.metaData.databaseProductName == 'PostgreSQL' } as ConnectionCallback<Boolean>)
        if (!postgres) {
            return
        }
        jdbc.queryForList(RESET_STATEMENTS, String).each { jdbc.queryForObject(it, Long) }
    }
}
