package com.egalaber.buildbruh

import javax.sql.DataSource

import org.springframework.beans.factory.annotation.Autowired

class TestDatabaseSpec extends BaseBuildBruhSpec {

    @Autowired
    DataSource dataSource

    // TC3
    def "The datasource is connected to the database that TEST_DB picks"() {
        given: 'TEST_DB unset means postgresql'
        String testDb = System.getenv('TEST_DB') ?: 'postgresql'
        Map<String, List<String>> expected = [
                mariadb   : ['MariaDB', '12.3'],
                mysql     : ['MySQL', '9.7'],
                postgresql: ['PostgreSQL', '18']
        ]
        String expectedProduct = expected[testDb][0]
        String expectedVersion = expected[testDb][1]

        when:
        String product = dataSource.connection.withCloseable { it.metaData.databaseProductName }
        String version = dataSource.connection.withCloseable { it.metaData.databaseProductVersion }

        then:
        product == expectedProduct
        version.startsWith(expectedVersion)
    }
}
