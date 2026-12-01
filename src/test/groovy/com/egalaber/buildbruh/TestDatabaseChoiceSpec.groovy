package com.egalaber.buildbruh

import spock.lang.Specification

class TestDatabaseChoiceSpec extends Specification {

    // TC2
    def "An unknown TEST_DB value fails and names the allowed values"() {
        when:
        TestDatabase.choose('oracle')

        then:
        Exception e = thrown()
        e.message.contains('mariadb')
        e.message.contains('mysql')
        e.message.contains('postgresql')
    }
}
