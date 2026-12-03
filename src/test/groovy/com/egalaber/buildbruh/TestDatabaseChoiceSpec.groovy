package com.egalaber.buildbruh

import org.testcontainers.postgresql.PostgreSQLContainer

import spock.lang.Specification

class TestDatabaseChoiceSpec extends Specification {

    // TC1
    def "An unset or blank TEST_DB picks the PostgreSQL container with the image the pom names"() {
        expect:
        def container = TestDatabase.choose(testDb)
        container instanceof PostgreSQLContainer
        container.dockerImageName == System.getProperty('test.postgresql.image')

        where:
        testDb << [null, '', '   ']
    }

    // TC2
    def "An unknown TEST_DB value fails, names the allowed values and says that unset means postgresql"() {
        when:
        TestDatabase.choose('oracle')

        then:
        Exception e = thrown()
        e.message.contains('mariadb')
        e.message.contains('mysql')
        e.message.contains('postgresql')
        e.message.contains("unset means 'postgresql'")
    }
}
