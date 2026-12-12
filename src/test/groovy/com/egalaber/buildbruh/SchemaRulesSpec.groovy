package com.egalaber.buildbruh

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

class SchemaRulesSpec extends BaseBuildBruhSpec {

    /** The 8 entity tables, which are owned by a Team (sorted). */
    private static final List<String> ENTITY_TABLES = ['branch', 'build', 'build_number', 'build_set_template',
                                                       'build_template', 'deployment', 'project', 'server']

    /** The 12 tables of the domain, which have a version for optimistic locking (sorted). */
    private static final List<String> VERSIONED_TABLES = ['app_user', 'branch', 'build', 'build_number', 'build_set_template',
                                                        'build_template', 'deployment', 'project', 'server', 'team',
                                                        'team_member', 'token']

    @Autowired
    JdbcTemplate jdbcTemplate

    // TC7 (task store-data)
    def "The 3 data owners have a non-null jsonb data column"() {
        when:
        List<String> dataColumns = jdbcTemplate.queryForList('''
                select table_name
                from information_schema.columns
                where table_schema = current_schema() and column_name = 'data'
                  and data_type = 'jsonb' and is_nullable = 'NO'
                ''', String).sort()

        then: 'build, deployment and build_template each have data, jsonb and not null'
        dataColumns == ['build', 'build_template', 'deployment']
    }

    // TC7 (task filter-builds-by-data)
    def "build has a GIN index on data with jsonb_path_ops"() {
        when:
        List<String> definitions = jdbcTemplate.queryForList('''
                select indexdef
                from pg_indexes
                where schemaname = current_schema() and tablename = 'build'
                ''', String)

        then:
        definitions.any { it.toLowerCase().contains('using gin (data jsonb_path_ops)') }
    }

    // TC6 (task filter-deployments-by-data)
    def "deployment has a GIN index idx_deployment_data on data with jsonb_path_ops"() {
        when:
        List<String> definitions = jdbcTemplate.queryForList('''
                select indexdef
                from pg_indexes
                where schemaname = current_schema() and tablename = 'deployment' and indexname = 'idx_deployment_data'
                ''', String)

        then:
        definitions.size() == 1
        definitions.first().toLowerCase().contains('using gin (data jsonb_path_ops)')
    }

    // TC1 (task optimistic-locking)
    def "Each of the 12 domain tables has a version column, bigint and not null"() {
        when:
        List<String> versioned = jdbcTemplate.queryForList('''
                select table_name
                from information_schema.columns
                where table_schema = current_schema() and column_name = 'version'
                  and data_type = 'bigint' and is_nullable = 'NO'
                ''', String).sort()

        then:
        versioned == VERSIONED_TABLES
    }

    // TC8
    def "The 8 entity tables have team_id, bigint and not null, with a foreign key to team"() {
        when:
        List<String> notNull = jdbcTemplate.queryForList("""
                select table_name
                from information_schema.columns
                where table_schema = current_schema() and column_name = 'team_id'
                  and data_type = 'bigint' and is_nullable = 'NO'
                """, String)
        List<String> foreignKeys = jdbcTemplate.queryForList("""
                select t.relname
                from pg_constraint c
                join pg_class t on t.oid = c.conrelid
                join pg_attribute a on a.attrelid = c.conrelid and a.attnum = any (c.conkey)
                where c.contype = 'f'
                  and c.connamespace = (select oid from pg_namespace where nspname = current_schema())
                  and c.confrelid = (select oid from pg_class where relname = 'team'
                                     and relnamespace = (select oid from pg_namespace where nspname = current_schema()))
                  and a.attname = 'team_id'
                """, String)

        then:
        notNull.findAll { it in ENTITY_TABLES }.sort() == ENTITY_TABLES
        foreignKeys.sort() == (ENTITY_TABLES + ['team_member', 'token']).sort()
    }

    // TC8
    def "The unique indexes start with team_id, and each entity table has an index on team_id"() {
        when:
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                select i.relname as index_name, t.relname as table_name, ix.indisunique as is_unique,
                       array_to_string(array(
                           select a.attname
                           from unnest(ix.indkey::int2[]) with ordinality k (attnum, ord)
                           join pg_attribute a on a.attrelid = ix.indrelid and a.attnum = k.attnum
                           order by k.ord), ', ') as columns
                from pg_index ix
                join pg_class i on i.oid = ix.indexrelid
                join pg_class t on t.oid = ix.indrelid
                where t.relnamespace = (select oid from pg_namespace where nspname = current_schema())
                """)
        Map<String, String> byIndex = rows.collectEntries {
            [(it.index_name.toString()): "${it.table_name} (${it.columns})${it.is_unique ? ' unique' : ''}".toString()]
        }

        then: 'unique per Team'
        byIndex['unq_server_name'] == 'server (team_id, name) unique'
        byIndex['unq_env_name'] == 'build_set_template (team_id, name) unique'
        byIndex['idx_project_branch'] == 'build_number (team_id, project, branch) unique'
        byIndex['idx_build_project_branch_number'] == 'build (team_id, project, branch, build_number) unique'

        and: 'every entity table has its index fk_<table>_team'
        ENTITY_TABLES.collectEntries { [(it): byIndex["fk_${it}_team".toString()]] } ==
                ENTITY_TABLES.collectEntries { [(it): "${it} (team_id)".toString()] }
    }

    // TC4 (guard; updated by task 02-spring-session-jdbc: not Spring Session's tables, which match session ids and attribute names exactly)
    def "Every text column of the application tables uses the collation case_accent_insensitive"() {
        when:
        List<Map<String, Object>> columns = jdbcTemplate.queryForList('''
                select c.table_name as table_name, c.column_name as column_name, c.collation_name as collation_name
                from information_schema.columns c
                join information_schema.tables t
                  on t.table_schema = c.table_schema and t.table_name = c.table_name
                where c.table_schema = current_schema()
                  and t.table_type = 'BASE TABLE'
                  and c.table_name <> 'flyway_schema_history'
                  and c.table_name not in ('spring_session', 'spring_session_attributes')
                  and c.data_type in ('character varying', 'character', 'text')
                ''')
        List<String> deviating = columns
                .findAll { it.collation_name != 'case_accent_insensitive' }
                .collect { "${it.table_name}.${it.column_name}: ${it.collation_name}".toString() }

        then:
        !columns.isEmpty()

        and:
        deviating == []
    }
}
