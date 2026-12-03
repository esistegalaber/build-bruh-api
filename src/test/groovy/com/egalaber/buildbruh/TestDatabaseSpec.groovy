package com.egalaber.buildbruh

import javax.sql.DataSource

import org.springframework.beans.factory.annotation.Autowired

class TestDatabaseSpec extends BaseBuildBruhSpec {

    @Autowired
    DataSource dataSource

    // The database is PostgreSQL 18 whatever TEST_DB says (#74)
    def "The datasource is connected to PostgreSQL 18"() {
        when:
        String product = dataSource.connection.withCloseable { it.metaData.databaseProductName }
        String version = dataSource.connection.withCloseable { it.metaData.databaseProductVersion }

        then:
        product == 'PostgreSQL'
        version.startsWith('18')
    }
}
