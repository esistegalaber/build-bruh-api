package com.egalaber.buildbruh

import org.flywaydb.core.Flyway
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.DriverManagerDataSource
import spock.lang.Shared
import spock.lang.Specification

/**
 * Migration V6 on a database that already holds rows: they have no owner, so it deletes them. The migration runs in a
 * schema of its own (migrated up to V5, filled with a row in every core table, then up to V6) in the test database,
 * outside any transaction, so it leaves the test schema alone.
 */
class TeamMigrationSpec extends Specification {

    private static final String SCHEMA = 'team_migration_check'

    /** The 12 entity tables and the 4 collection and join tables. */
    private static final List<String> CORE_TABLES = ['build_number', 'build', 'build_label', 'build_set_template',
                                                     'build_template', 'build_template_labels', 'project', 'branch',
                                                     'server', 'deployment', 'deployed_builds', 'deployment_label',
                                                     'label_definition', 'label_definition_allowed_value',
                                                     'label_definition_value_style', 'setting']

    /** The database of TestDatabase (one container for the JVM; starting a running one does nothing). */
    @Shared
    DriverManagerDataSource database = connect('')

    /** The same database, its connections set to the scratch schema. */
    @Shared
    DriverManagerDataSource scratchSchema = connect("currentSchema=${SCHEMA}")

    private static DriverManagerDataSource connect(String parameter) {
        TestDatabase.DATABASE.start()
        String url = TestDatabase.DATABASE.jdbcUrl
        new DriverManagerDataSource(parameter ? url + (url.contains('?') ? '&' : '?') + parameter : url,
                TestDatabase.DATABASE.username, TestDatabase.DATABASE.password)
    }

    def setup() {
        new JdbcTemplate(database).execute("drop schema if exists ${SCHEMA} cascade".toString())
    }

    def cleanup() {
        new JdbcTemplate(database).execute("drop schema if exists ${SCHEMA} cascade".toString())
    }

    // TC8
    def "V6, run on a database holding V1 rows, leaves the core tables empty"() {
        given: 'a database at V5 with a row in every core table'
        flyway('5').migrate()
        JdbcTemplate scratch = new JdbcTemplate(scratchSchema)
        [
                "insert into build_number (branch, number, project) values ('main', 1, 'backend')",
                "insert into build (id, branch, build_number, project) values (1, 'main', 1, 'backend')",
                "insert into build_label (build_id, label_key, label_value) values (1, 'k', 'v')",
                "insert into build_set_template (id, name) values (1, 'staging')",
                "insert into build_template (id, branch, project, build_set_template_id) values (1, 'main', 'backend', 1)",
                "insert into build_template_labels (build_template_id, labels, labels_key) values (1, 'v', 'k')",
                "insert into project (id, name) values (1, 'backend')",
                "insert into branch (name, project_id) values ('main', 1)",
                "insert into server (id, name) values (1, 'prod')",
                "insert into deployment (id, deployed_at, server_id) values (1, now(), 1)",
                "insert into deployed_builds (deployment_id, build_id) values (1, 1)",
                "insert into deployment_label (deployment_id, label_key, label_value) values (1, 'k', 'v')",
                "insert into label_definition (id, label_key) values (1, 'env')",
                "insert into label_definition_allowed_value (label_definition_id, position, label_value) values (1, 0, 'dev')",
                "insert into label_definition_value_style (label_definition_id, label_value, style) values (1, 'dev', 'INFO')",
                "insert into setting (setting_key, setting_value) values ('label.validation', 'OFF')"
        ].each { scratch.execute(it) }
        assert CORE_TABLES.every { scratch.queryForObject("select count(*) from ${it}".toString(), Long) == 1 }

        when:
        flyway('6').migrate()

        then:
        counts(scratch) == CORE_TABLES.collectEntries { [(it): 0L] }
    }

    private static Map<String, Long> counts(JdbcTemplate scratch) {
        CORE_TABLES.collectEntries { [(it): scratch.queryForObject("select count(*) from ${it}".toString(), Long)] }
    }

    private Flyway flyway(String target) {
        Flyway.configure().dataSource(database).schemas(SCHEMA).defaultSchema(SCHEMA).target(target).load()
    }
}
