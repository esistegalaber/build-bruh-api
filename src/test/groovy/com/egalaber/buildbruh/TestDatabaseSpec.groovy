package com.egalaber.buildbruh

import javax.sql.DataSource

import org.springframework.beans.factory.annotation.Autowired

class TestDatabaseSpec extends BaseBuildBruhSpec {

    @Autowired
    DataSource dataSource

    // TC1
    def "The datasource is connected to the database that TEST_DB picks"() {
        given: 'TEST_DB unset means mariadb'
        String testDb = System.getenv('TEST_DB') ?: 'mariadb'
        String expectedProduct = testDb == 'mysql' ? 'MySQL' : 'MariaDB'
        String expectedVersion = testDb == 'mysql' ? '9.7' : '12.3'

        when:
        String product = dataSource.connection.withCloseable { it.metaData.databaseProductName }
        String version = dataSource.connection.withCloseable { it.metaData.databaseProductVersion }

        then:
        product == expectedProduct
        version.startsWith(expectedVersion)
    }
}
