package com.egalaber.buildbruh

import javax.sql.DataSource

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

class SchemaNamesSpec extends BaseBuildBruhSpec {

    /** Every application table with its columns (sorted); the same on MariaDB, MySQL and PostgreSQL. */
    private static final Map<String, List<String>> COLUMNS = [
            branch                        : ['active', 'id', 'name', 'project_id'],
            build                         : ['branch', 'build_number', 'id', 'project'],
            build_label                   : ['build_id', 'id', 'label_key', 'label_value'],
            build_number                  : ['branch', 'id', 'number', 'project'],
            build_set_template            : ['id', 'name'],
            build_template                : ['branch', 'build_number', 'build_set_template_id', 'id', 'project'],
            build_template_labels         : ['build_template_id', 'labels', 'labels_key'],
            deployed_builds               : ['build_id', 'deployment_id'],
            deployment                    : ['deployed_at', 'id', 'server_id'],
            deployment_label              : ['deployment_id', 'id', 'label_key', 'label_value'],
            label_definition              : ['applies_to_build', 'applies_to_deployment', 'description', 'display_name', 'id',
                                             'label_key', 'label_type', 'pattern', 'style'],
            label_definition_allowed_value: ['label_definition_id', 'label_value', 'position'],
            label_definition_value_style  : ['label_definition_id', 'label_value', 'style'],
            project                       : ['active', 'id', 'name'],
            server                        : ['description', 'id', 'name', 'nick_name'],
            setting                       : ['setting_key', 'setting_value']
    ]

    /** Every index that isn't a primary key, by table (primary-key index names differ: PRIMARY or <table>_pkey). */
    private static final Map<String, List<String>> INDEXES = [
            branch                        : ['fk_project_id'],
            build                         : ['idx_build_project_branch_number'],
            build_label                   : ['fk_build', 'idx_build_label_key'],
            build_number                  : ['idx_project_branch'],
            build_set_template            : ['unq_env_name'],
            build_template                : ['fk_build_set_template'],
            deployed_builds               : ['fk_build_id', 'fk_deployment_id'],
            deployment                    : ['fk_deploy_server'],
            deployment_label              : ['fk_deployment', 'idx_deployment_label_key'],
            label_definition              : ['unq_label_definition_key'],
            server                        : ['unq_server_name']
    ]

    @Autowired
    JdbcTemplate jdbcTemplate

    @Autowired
    DataSource dataSource

    // TC4
    def "The application tables, their columns and indexes are named the same on every database"() {
        given:
        boolean postgres = dataSource.connection.withCloseable { it.metaData.databaseProductName == 'PostgreSQL' }
        String schema = postgres ? 'current_schema()' : 'database()'

        when:
        List<Map<String, Object>> columnRows = jdbcTemplate.queryForList("""
                select c.table_name as table_name, c.column_name as column_name
                from information_schema.columns c
                join information_schema.tables t
                  on t.table_schema = c.table_schema and t.table_name = c.table_name
                where c.table_schema = ${schema}
                  and t.table_type = 'BASE TABLE'
                  and c.table_name <> 'flyway_schema_history'
                """.toString())
        List<Map<String, Object>> indexRows = postgres
                ? jdbcTemplate.queryForList('''
                        select i.tablename as table_name, i.indexname as index_name
                        from pg_indexes i
                        where i.schemaname = current_schema()
                          and i.tablename <> 'flyway_schema_history'
                          and not exists (select 1 from pg_constraint k
                                          where k.contype = 'p' and k.conname = i.indexname
                                            and k.connamespace = (select oid from pg_namespace where nspname = current_schema()))
                        ''')
                : jdbcTemplate.queryForList('''
                        select distinct s.table_name as table_name, s.index_name as index_name
                        from information_schema.statistics s
                        where s.table_schema = database()
                          and s.table_name <> 'flyway_schema_history'
                          and s.index_name <> 'PRIMARY'
                        ''')

        and:
        Map<String, List<String>> actualColumns = columnRows.groupBy { it.table_name.toString() }
                .collectEntries { table, rows -> [(table): rows*.column_name*.toString().sort()] }
        Map<String, List<String>> actualIndexes = indexRows.groupBy { it.table_name.toString() }
                .collectEntries { table, rows -> [(table): rows*.index_name*.toString().sort()] }

        then:
        actualColumns.sort() == COLUMNS.sort()

        and:
        actualIndexes.sort() == INDEXES.sort()
    }
}
