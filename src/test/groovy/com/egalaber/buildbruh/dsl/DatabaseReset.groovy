package com.egalaber.buildbruh.dsl

import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.ResultSet

/** Empties the database before a state is written. Uses the connection it is given and neither commits nor closes it. */
class DatabaseReset {

    /** The tables of the schema the DSL knows. Every other table, except Flyway's, makes `reset` fail. */
    static final Set<String> KNOWN_TABLES = [
            'app_user', 'branch', 'build', 'build_number', 'build_set_template', 'build_template', 'deployed_builds',
            'deployment', 'project', 'server', 'spring_session', 'spring_session_attributes', 'team', 'team_member', 'token',
    ] as Set
    private static final String FLYWAY_TABLE = 'flyway_schema_history'

    /**
     * Empties every table and restarts the sequences. Fails, naming the table, and changes nothing when the database has a
     * table the DSL doesn't know.
     */
    static void reset(Connection connection) {
        Set<String> tables = tables(connection)
        Set<String> unknown = tables - KNOWN_TABLES
        if (unknown) {
            throw new IllegalStateException("The database has tables the state DSL doesn't know: ${unknown.sort().join(', ')}. " +
                    'Add them to DatabaseReset.KNOWN_TABLES (and to the writer if they are to be declared) before resetting.')
        }
        if (tables.isEmpty()) {
            return
        }
        PreparedStatement statement = connection.prepareStatement(
                'truncate table ' + tables.sort().collect { '"' + it + '"' }.join(', ') + ' restart identity cascade')
        try {
            statement.execute()
        } finally {
            statement.close()
        }
    }

    /** The tables of the current schema, except Flyway's. */
    private static Set<String> tables(Connection connection) {
        Set<String> tables = [] as Set
        PreparedStatement statement = connection.prepareStatement('''select table_name from information_schema.tables
                where table_schema = current_schema() and table_type = 'BASE TABLE' and table_name <> ?''')
        try {
            statement.setString(1, FLYWAY_TABLE)
            ResultSet result = statement.executeQuery()
            try {
                while (result.next()) {
                    tables << result.getString(1)
                }
            } finally {
                result.close()
            }
        } finally {
            statement.close()
        }
        tables
    }
}
