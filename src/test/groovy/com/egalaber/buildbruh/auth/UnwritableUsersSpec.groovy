package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.api.BaseRestSpec
import groovy.transform.TypeChecked
import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.Statement
import javax.sql.DataSource
import org.postgresql.util.PSQLException
import org.springframework.beans.factory.annotation.Autowired

/**
 * The "user can't be stored" failure of {@link UnwritableUsers}: it makes storing a user fail with a real database
 * error, and lifting it leaves every connection of the API's pool able to write, whenever the connection was opened.
 */
class UnwritableUsersSpec extends BaseRestSpec {

    private static final String INSERT_USER = '''
            insert into app_user (provider, provider_user_id, login, created_at, last_sign_in_at)
            values ('github', 4242, 'unwritable', now(), now())
            '''

    @Autowired
    DataSource dataSource

    /** The app tables are empty: the spec writes and reads app_user itself. */
    @Override
    @TypeChecked
    void buildBruhState() {
    }

    // TC1
    def "A connection taken from the pool while the failure is on can write once it is lifted"() {
        given:
        UnwritableUsers.on(dataSource)
        Connection held = dataSource.connection

        when:
        UnwritableUsers.off(dataSource)
        int inserted
        try (Statement statement = held.createStatement()) {
            inserted = statement.executeUpdate(INSERT_USER)
        }

        then:
        inserted == 1

        cleanup:
        held?.close()
        UnwritableUsers.off(dataSource)
    }

    // TC2
    def "While the failure is on, storing a user fails with a database error and reading still works"() {
        given:
        UnwritableUsers.on(dataSource)

        when:
        try (Connection connection = dataSource.connection
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(INSERT_USER)
        }

        then:
        thrown(PSQLException)

        when:
        int rows
        try (Connection connection = dataSource.connection
             PreparedStatement statement = connection.prepareStatement('select count(*) from app_user')
             ResultSet result = statement.executeQuery()) {
            result.next()
            rows = result.getInt(1)
        }

        then:
        rows == 0

        cleanup:
        UnwritableUsers.off(dataSource)
    }
}
