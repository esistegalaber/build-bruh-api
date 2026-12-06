package com.egalaber.buildbruh

import java.sql.Connection
import java.sql.ResultSet
import java.sql.Statement
import javax.sql.DataSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.TestExecutionListeners

/**
 * The state a spec declares with {@code dbState()} is what the database holds before each test: committed, and nothing
 * left over from earlier tests ({@link LeftoverRowsListener} leaves a Team and a server behind before each one).
 */
@TestExecutionListeners(listeners = [LeftoverRowsListener], mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS)
class StateListenerSpec extends BaseBuildBruhSpec {

    @Autowired
    DataSource dataSource

    @Autowired
    JdbcTemplate jdbc

    @Override
    Closure dbState() {
        return {
            team('test-team') {
                token 'ci', secret: 'bruh_statelistenerspec0000000000'
                build('backend', 'main', 1) { data qa: 'passed' }
                server 'srv-1'
            }
            team('other-team') { }
        }
    }

    // TC1
    def "A spec with a dbState has exactly its declared rows, committed, whatever earlier tests left behind"() {
        expect: 'the state was written for the spec'
        written != null

        when: 'a second connection, outside the test transaction, looks at the database'
        List<String> teams = viaSecondConnection('select login from team order by login')
        List<String> servers = viaSecondConnection('select name from server order by name')
        List<String> builds = viaSecondConnection('select project || \'/\' || branch || \'#\' || build_number from build')

        then: 'only the declared Teams exist: the Team an earlier test left is gone'
        teams == ['other-team', 'test-team']

        and:
        servers == ['srv-1']

        and:
        builds == ['backend/main#1']
    }

    // TC2
    def "The handles of the written state are the ids of the rows, and test-team has the id TEST_TEAM_ID"() {
        expect:
        written != null

        and:
        written.team('test-team').id == TEST_TEAM_ID
        written.team('test-team').id == jdbc.queryForObject('select id from team where login = \'test-team\'', Long)

        and:
        written.team('other-team').id == jdbc.queryForObject('select id from team where login = \'other-team\'', Long)

        and:
        written.build('test-team', 'backend', 'main', 1).id == jdbc.queryForObject(
                'select id from build where project = \'backend\' and branch = \'main\' and build_number = 1', Long)

        and:
        written.server('test-team', 'srv-1').id == jdbc.queryForObject('select id from server where name = \'srv-1\'', Long)

        and:
        written.token('test-team', 'ci').id == jdbc.queryForObject('select id from token where name = \'ci\'', Long)
    }

    private List<String> viaSecondConnection(String sql) {
        List<String> values = []
        Connection connection = dataSource.connection
        try {
            Statement statement = connection.createStatement()
            try {
                ResultSet rows = statement.executeQuery(sql)
                try {
                    while (rows.next()) {
                        values << rows.getString(1)
                    }
                } finally {
                    rows.close()
                }
            } finally {
                statement.close()
            }
        } finally {
            connection.close()
        }
        values
    }
}
