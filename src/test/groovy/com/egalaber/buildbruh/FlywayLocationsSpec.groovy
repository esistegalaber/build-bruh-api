package com.egalaber.buildbruh

import java.sql.Connection
import java.sql.DatabaseMetaData
import java.sql.SQLException
import javax.sql.DataSource

import org.flywaydb.core.api.configuration.FluentConfiguration
import org.springframework.mock.env.MockEnvironment
import spock.lang.Specification

class FlywayLocationsSpec extends Specification {

    private DataSource dataSourceOf(String productName) {
        DatabaseMetaData metaData = Stub() { getDatabaseProductName() >> productName }
        Connection connection = Stub() { getMetaData() >> metaData }
        Stub(DataSource) { getConnection() >> connection }
    }

    def "The location follows the database: PostgreSQL has its own set, MariaDB and MySQL share one"() {
        expect:
        FlywayLocations.locationFor(product) == location

        where:
        product      | location
        'PostgreSQL' | 'classpath:db/migration/postgresql'
        'MariaDB'    | 'classpath:db/migration/mysql'
        'MySQL'      | 'classpath:db/migration/mysql'
    }

    def "customize sets the location of the connected database"() {
        given:
        FluentConfiguration configuration = new FluentConfiguration().dataSource(dataSourceOf(product))

        when:
        new FlywayLocations(new MockEnvironment()).customize(configuration)

        then:
        configuration.locations*.toString() == [location]

        where:
        product      | location
        'PostgreSQL' | 'classpath:db/migration/postgresql'
        'MySQL'      | 'classpath:db/migration/mysql'
    }

    def "customize leaves locations alone that the operator set"() {
        given:
        FluentConfiguration configuration = new FluentConfiguration().dataSource(dataSourceOf('PostgreSQL'))
        MockEnvironment environment = new MockEnvironment().withProperty('spring.flyway.locations', 'classpath:custom')

        when:
        new FlywayLocations(environment).customize(configuration)

        then:
        configuration.locations*.toString() == ['classpath:db/migration']
    }

    def "customize fails when the database can't be asked"() {
        given:
        FluentConfiguration configuration = new FluentConfiguration()
                .dataSource(Stub(DataSource) { getConnection() >> { throw new SQLException('down') } })

        when:
        new FlywayLocations(new MockEnvironment()).customize(configuration)

        then:
        IllegalStateException e = thrown()
        e.cause.message == 'down'
    }
}
