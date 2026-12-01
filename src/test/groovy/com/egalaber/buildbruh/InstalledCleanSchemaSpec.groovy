package com.egalaber.buildbruh

import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.DriverManagerDataSource
import spock.lang.IgnoreIf

// MariaDB and MySQL only: PostgreSQL has no installation made with #52's schema.
@IgnoreIf({ env.TEST_DB == 'postgresql' })
class InstalledCleanSchemaSpec extends BaseBuildBruhSpec {

    private static final String INSTALLED_SCHEMA = 'installed_clean'

    @Autowired
    HikariDataSource dataSource

    @Autowired
    Flyway appFlyway

    DriverManagerDataSource admin
    DriverManagerDataSource installed

    def setup() {
        // The test container's user may not create databases, but its root user has the same password.
        String url = dataSource.jdbcUrl
        String base = url.substring(0, url.lastIndexOf('/') + 1)
        admin = new DriverManagerDataSource(base, 'root', dataSource.password)
        installed = new DriverManagerDataSource(base + INSTALLED_SCHEMA, 'root', dataSource.password)
        new JdbcTemplate(admin).with {
            execute("drop database if exists ${INSTALLED_SCHEMA}".toString())
            execute("create database ${INSTALLED_SCHEMA}".toString())
        }
    }

    def cleanup() {
        new JdbcTemplate(admin).execute("drop database if exists ${INSTALLED_SCHEMA}".toString())
    }

    // TC6 (guard)
    def "A database migrated with the clean V1__Schema.sql of #52 passes the app's validation and stays unchanged"() {
        given: 'an empty database migrated with a copy of #52\'s V1__Schema.sql, kept as a test resource'
        Flyway.configure()
                .dataSource(installed)
                .locations('classpath:db/clean-v1')
                .load()
                .migrate()
        JdbcTemplate jdbc = new JdbcTemplate(installed)
        def snapshot = {
            [
                    jdbc.queryForList("select table_name, table_collation from information_schema.tables where table_schema = '${INSTALLED_SCHEMA}' order by table_name".toString()),
                    jdbc.queryForList('select version, checksum, success from flyway_schema_history order by installed_rank')
            ]
        }
        def before = snapshot()

        when: "the app's Flyway configuration validates it"
        Flyway.configure()
                .configuration(appFlyway.configuration)
                .dataSource(installed)
                .load()
                .validate()

        then: 'it passes'
        noExceptionThrown()

        and:
        snapshot() == before
    }
}
