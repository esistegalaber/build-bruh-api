package com.egalaber.buildbruh

import org.testcontainers.postgresql.PostgreSQLContainer

import spock.lang.Specification

class TestDatabaseChoiceSpec extends Specification {

    // Unchanged from #73: unset or blank is PostgreSQL
    def "An unset or blank TEST_DB picks the PostgreSQL container with the image the pom names"() {
        expect:
        def container = TestDatabase.choose(testDb)
        container instanceof PostgreSQLContainer
        container.dockerImageName == System.getProperty('test.postgresql.image')

        where:
        testDb << [null, '', '   ']
    }

    // TC3: TEST_DB is ignored, so a leftover value from the days of MariaDB and MySQL still picks PostgreSQL
    def "A leftover TEST_DB still picks the PostgreSQL container with the image from test.postgresql.image"() {
        expect:
        def container = TestDatabase.choose(testDb)
        container instanceof PostgreSQLContainer
        container.dockerImageName == System.getProperty('test.postgresql.image')

        where:
        testDb << ['mariadb']
    }
}
