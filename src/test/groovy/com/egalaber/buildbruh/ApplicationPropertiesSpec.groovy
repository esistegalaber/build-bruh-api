package com.egalaber.buildbruh

import spock.lang.Specification

class ApplicationPropertiesSpec extends Specification {

    // TC4
    def "The shipped application.properties connects to the PostgreSQL on localhost with the build_bruh credentials"() {
        given: 'the application.properties on the classpath, as the API ships it'
        Properties properties = new Properties()
        getClass().getResourceAsStream('/application.properties').withCloseable { properties.load(it) }

        expect:
        properties.getProperty('spring.datasource.url') == 'jdbc:postgresql://localhost:5432/build_bruh'
        properties.getProperty('spring.datasource.username') == 'build_bruh'
        properties.getProperty('spring.datasource.password') == 'build_bruh'
    }
}
