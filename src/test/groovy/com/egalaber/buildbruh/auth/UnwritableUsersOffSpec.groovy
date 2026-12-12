package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.api.BaseRestSpec
import groovy.transform.TypeChecked
import java.sql.Connection
import java.sql.Statement
import javax.sql.DataSource
import org.springframework.beans.factory.annotation.Autowired

/** Lifting {@link UnwritableUsers} is safe whether or not it is on, and as often as needed. */
class UnwritableUsersOffSpec extends BaseRestSpec {

    @Autowired
    DataSource dataSource

    @Override
    @TypeChecked
    void buildBruhState() {
    }

    def "Lifting the failure when it is not on, or twice, changes nothing"() {
        when:
        UnwritableUsers.off(dataSource)
        UnwritableUsers.on(dataSource)
        UnwritableUsers.off(dataSource)
        UnwritableUsers.off(dataSource)
        int inserted
        try (Connection connection = dataSource.connection
             Statement statement = connection.createStatement()) {
            inserted = statement.executeUpdate('''
                    insert into app_user (provider, provider_user_id, login, created_at, last_sign_in_at)
                    values ('github', 4243, 'lifted', now(), now())
                    ''')
        }

        then:
        inserted == 1
    }

    def "Switching the failure on twice is fine"() {
        when:
        UnwritableUsers.on(dataSource)
        UnwritableUsers.on(dataSource)

        then:
        noExceptionThrown()

        cleanup:
        UnwritableUsers.off(dataSource)
    }
}
