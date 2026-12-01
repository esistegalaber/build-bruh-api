package com.egalaber.buildbruh

import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import org.flywaydb.core.api.exception.FlywayValidateException
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.DriverManagerDataSource
import spock.lang.IgnoreIf

// The old migrations are MySQL syntax and no PostgreSQL installation predates the clean schema (issue #53).
@IgnoreIf({ env.TEST_DB == 'postgresql' })
class LegacySchemaSpec extends BaseBuildBruhSpec {

    private static final String LEGACY_SCHEMA = 'legacy_install'

    @Autowired
    HikariDataSource dataSource

    @Autowired
    Flyway appFlyway

    DriverManagerDataSource admin
    DriverManagerDataSource legacy

    def setup() {
        // The test container's user may not create databases, but its root user has the same password.
        String url = dataSource.jdbcUrl
        String base = url.substring(0, url.lastIndexOf('/') + 1)
        admin = new DriverManagerDataSource(base, 'root', dataSource.password)
        legacy = new DriverManagerDataSource(base + LEGACY_SCHEMA, 'root', dataSource.password)
        new JdbcTemplate(admin).with {
            execute("drop database if exists ${LEGACY_SCHEMA}".toString())
            execute("create database ${LEGACY_SCHEMA}".toString())
        }
    }

    def cleanup() {
        new JdbcTemplate(admin).execute("drop database if exists ${LEGACY_SCHEMA}".toString())
    }

    // TC6
    def "The app refuses a database migrated with the previous migrations and changes nothing in it"() {
        given: 'an empty database migrated with V1_1 to V1_3, kept as a test resource'
        Flyway.configure()
                .dataSource(legacy)
                .locations('classpath:db/legacy-migration')
                .load()
                .migrate()
        JdbcTemplate jdbc = new JdbcTemplate(legacy)
        def snapshot = {
            [
                    jdbc.queryForList("select table_name, table_collation from information_schema.tables where table_schema = '${LEGACY_SCHEMA}' order by table_name".toString()),
                    jdbc.queryForList('select version, checksum, success from flyway_schema_history order by installed_rank')
            ]
        }
        def before = snapshot()

        when: "the app's Flyway configuration migrates it, as the app does at start"
        Flyway.configure()
                .configuration(appFlyway.configuration)
                .dataSource(legacy)
                .load()
                .migrate()

        then: 'it fails'
        thrown(FlywayValidateException)

        and:
        snapshot() == before
    }
}
