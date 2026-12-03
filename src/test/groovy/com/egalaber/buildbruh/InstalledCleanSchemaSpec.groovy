package com.egalaber.buildbruh

import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.DriverManagerDataSource

class InstalledCleanSchemaSpec extends BaseBuildBruhSpec {

    private static final String INSTALLED_DATABASE = 'installed_v060'

    @Autowired
    HikariDataSource dataSource

    @Autowired
    Flyway appFlyway

    DriverManagerDataSource admin
    DriverManagerDataSource installed

    def setup() {
        // The test container's user owns the server, so it may create databases.
        String url = dataSource.jdbcUrl
        admin = new DriverManagerDataSource(url, dataSource.username, dataSource.password)
        installed = new DriverManagerDataSource(
                url.replaceFirst(/(jdbc:postgresql:\/\/[^\/]+\/)[^?]*/, '$1' + INSTALLED_DATABASE),
                dataSource.username, dataSource.password)
        new JdbcTemplate(admin).with {
            execute("drop database if exists ${INSTALLED_DATABASE} with (force)".toString())
            execute("create database ${INSTALLED_DATABASE}".toString())
        }
    }

    def cleanup() {
        new JdbcTemplate(admin).execute("drop database if exists ${INSTALLED_DATABASE} with (force)".toString())
    }

    // TC2 (guard)
    def "A database migrated with v0.6.0's V1__Schema.sql passes the app's validation and stays unchanged"() {
        given: 'an empty database migrated with a copy of v0.6.0\'s V1__Schema.sql, kept as a test resource'
        Flyway.configure()
                .dataSource(installed)
                .locations('classpath:db/installed-v0.6.0')
                .load()
                .migrate()
        JdbcTemplate jdbc = new JdbcTemplate(installed)
        def snapshot = {
            [
                    jdbc.queryForList("select table_name from information_schema.tables where table_schema = 'public' order by table_name"),
                    jdbc.queryForList("select table_name, column_name, data_type, collation_name from information_schema.columns where table_schema = 'public' order by table_name, ordinal_position"),
                    jdbc.queryForList("select indexname, indexdef from pg_indexes where schemaname = 'public' order by indexname"),
                    jdbc.queryForList('select collname from pg_collation c join pg_namespace n on n.oid = c.collnamespace where n.nspname = \'public\' order by collname'),
                    jdbc.queryForList('select version, script, checksum, success from flyway_schema_history order by installed_rank')
            ]
        }
        def before = snapshot()

        when: "the app's Flyway configuration validates it, from the app's own location (later migrations are pending)"
        Flyway.configure()
                .configuration(appFlyway.configuration)
                .dataSource(installed)
                .ignoreMigrationPatterns('*:pending')
                .load()
                .validate()

        then: 'it passes'
        noExceptionThrown()

        and:
        snapshot() == before
        before[4]*.script == ['V1__Schema.sql']
    }
}
