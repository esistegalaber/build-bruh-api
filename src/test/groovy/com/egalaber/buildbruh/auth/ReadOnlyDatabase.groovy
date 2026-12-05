package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.TestDatabase
import com.zaxxer.hikari.HikariDataSource
import java.sql.Connection
import java.sql.DriverManager
import java.sql.Statement
import javax.sql.DataSource
import org.testcontainers.containers.JdbcDatabaseContainer

/**
 * Makes the test database refuse writes, so that storing something fails with a real database error while reading
 * still works. The setting is the database's default for new sessions, so the API's pool must drop its open
 * connections for it to take effect (and again when it is lifted). Always lift it in a {@code cleanup:} block.
 */
class ReadOnlyDatabase {

    static void on(DataSource apiPool) {
        change(apiPool, 'set default_transaction_read_only = on')
    }

    static void off(DataSource apiPool) {
        change(apiPool, 'reset default_transaction_read_only')
    }

    private static void change(DataSource apiPool, String setting) {
        JdbcDatabaseContainer database = TestDatabase.DATABASE
        try (Connection connection = DriverManager.getConnection(database.jdbcUrl, database.username, database.password)
             Statement statement = connection.createStatement()) {
            // this session may itself have started read-only
            statement.execute('set default_transaction_read_only = off')
            statement.execute("alter database \"${database.databaseName}\" ${setting}".toString())
        }
        apiPool.unwrap(HikariDataSource).hikariPoolMXBean?.softEvictConnections()
    }
}
