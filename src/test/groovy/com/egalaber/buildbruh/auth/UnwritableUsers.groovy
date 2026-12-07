package com.egalaber.buildbruh.auth

import java.sql.Connection
import java.sql.Statement
import javax.sql.DataSource

/**
 * Makes writes to app_user fail with a real database error while reading still works. A trigger applies to every
 * connection at once, whenever it was opened, so no connection stays unwritable after {@link #off}. Always lift it
 * in a {@code cleanup:} block.
 */
class UnwritableUsers {

    private static final String FUNCTION = 'unwritable_users_fail'
    private static final String TRIGGER = 'unwritable_users'

    static void on(DataSource dataSource) {
        run(dataSource, [
                """
                create or replace function ${FUNCTION}() returns trigger language plpgsql as \$\$
                begin
                    raise exception 'app_user is unwritable (test)';
                end
                \$\$
                """,
                "drop trigger if exists ${TRIGGER} on app_user",
                """
                create trigger ${TRIGGER} before insert or update on app_user
                for each row execute function ${FUNCTION}()
                """
        ])
    }

    /** Idempotent: leaves nothing behind whether or not {@link #on} ran. */
    static void off(DataSource dataSource) {
        run(dataSource, [
                "drop trigger if exists ${TRIGGER} on app_user",
                "drop function if exists ${FUNCTION}()"
        ])
    }

    private static void run(DataSource dataSource, List<String> statements) {
        try (Connection connection = dataSource.connection
             Statement statement = connection.createStatement()) {
            statements.each { statement.execute(it.toString()) }
        }
    }
}
