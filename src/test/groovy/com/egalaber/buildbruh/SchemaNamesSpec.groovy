package com.egalaber.buildbruh

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

class SchemaNamesSpec extends BaseBuildBruhSpec {

    /** Every application table with its columns (sorted); as Flyway creates them. */
    private static final Map<String, List<String>> COLUMNS = [
            app_user                      : ['avatar_url', 'created_at', 'id', 'last_sign_in_at', 'login', 'name', 'provider',
                                             'provider_user_id', 'version'],
            branch                        : ['active', 'id', 'name', 'project_id', 'team_id', 'version'],
            build                         : ['branch', 'build_number', 'data', 'id', 'project', 'team_id', 'version'],
            build_number                  : ['branch', 'id', 'number', 'project', 'team_id', 'version'],
            build_set_template            : ['id', 'name', 'team_id', 'version'],
            build_template                : ['branch', 'build_number', 'build_set_template_id', 'data', 'id', 'project', 'team_id',
                                             'version'],
            deployed_builds               : ['build_id', 'deployment_id'],
            deployment                    : ['data', 'deployed_at', 'id', 'server_id', 'team_id', 'version'],
            project                       : ['active', 'id', 'name', 'team_id', 'version'],
            server                        : ['description', 'id', 'name', 'nick_name', 'team_id', 'version'],
            spring_session                : ['creation_time', 'expiry_time', 'last_access_time', 'max_inactive_interval',
                                             'primary_id', 'principal_name', 'session_id'],
            spring_session_attributes     : ['attribute_bytes', 'attribute_name', 'session_primary_id'],
            team                          : ['avatar_url', 'created_at', 'id', 'login', 'provider', 'provider_id', 'version'],
            team_member                   : ['id', 'joined_at', 'team_id', 'user_id', 'version'],
            token                         : ['created_at', 'created_by', 'id', 'name', 'prefix', 'revoked_at', 'secret_hash',
                                             'team_id', 'version']
    ]

    /** Every index that isn't a primary key, by table (the primary keys are named <table>_pkey). */
    private static final Map<String, List<String>> INDEXES = [
            app_user                      : ['unq_app_user_provider_user'],
            branch                        : ['fk_branch_team', 'fk_project_id'],
            build                         : ['fk_build_team', 'idx_build_data', 'idx_build_project_branch_number'],
            build_number                  : ['fk_build_number_team', 'idx_project_branch'],
            build_set_template            : ['fk_build_set_template_team', 'unq_env_name'],
            build_template                : ['fk_build_set_template', 'fk_build_template_team'],
            deployed_builds               : ['fk_build_id', 'fk_deployment_id'],
            deployment                    : ['fk_deploy_server', 'fk_deployment_team', 'idx_deployment_data'],
            project                       : ['fk_project_team'],
            server                        : ['fk_server_team', 'unq_server_name'],
            spring_session                : ['idx_spring_session_expiry_time', 'idx_spring_session_principal_name',
                                             'unq_spring_session_session_id'],
            team                          : ['unq_team_provider_id'],
            team_member                   : ['unq_team_member_team_user'],
            token                         : ['unq_token_secret_hash']
    ]

    /** The 8 entity tables, which are owned by a Team (sorted). */
    private static final List<String> ENTITY_TABLES = ['branch', 'build', 'build_number', 'build_set_template',
                                                       'build_template', 'deployment', 'project', 'server']

    /** The 12 tables of the domain, which have a version for optimistic locking (sorted). */
    private static final List<String> VERSIONED_TABLES = ['app_user', 'branch', 'build', 'build_number', 'build_set_template',
                                                        'build_template', 'deployment', 'project', 'server', 'team',
                                                        'team_member', 'token']

    /** The tables that held labels and settings, which the schema no longer has. */
    private static final List<String> DROPPED_TABLES = ['build_label', 'build_template_labels', 'deployment_label',
                                                        'label_definition', 'label_definition_allowed_value',
                                                        'label_definition_value_style', 'setting']

    @Autowired
    JdbcTemplate jdbcTemplate

    // TC5 (updated by task optimistic-locking: version)
    def "app_user has exactly the columns of a stored GitHub user and nothing else"() {
        when:
        List<String> columns = jdbcTemplate.queryForList('''
                select column_name
                from information_schema.columns
                where table_schema = current_schema() and table_name = 'app_user'
                ''', String).sort()

        then:
        columns == ['avatar_url', 'created_at', 'id', 'last_sign_in_at', 'login', 'name', 'provider', 'provider_user_id', 'version']
    }

    // TC5 (store-teams, updated by task optimistic-locking: version)
    def "team has exactly the columns of a stored organisation and nothing else"() {
        when:
        List<String> columns = jdbcTemplate.queryForList('''
                select column_name
                from information_schema.columns
                where table_schema = current_schema() and table_name = 'team'
                ''', String).sort()

        then:
        columns == ['avatar_url', 'created_at', 'id', 'login', 'provider', 'provider_id', 'version']
    }

    // task 02-bitbucket-sign-in: V2
    def "The provider ids of users and Teams are text, as Bitbucket's are UUIDs"() {
        expect:
        jdbcTemplate.queryForObject('''
                select data_type from information_schema.columns
                where table_schema = current_schema() and table_name = 'app_user' and column_name = 'provider_user_id'
                ''', String) == 'character varying'
        jdbcTemplate.queryForObject('''
                select data_type from information_schema.columns
                where table_schema = current_schema() and table_name = 'team' and column_name = 'provider_id'
                ''', String) == 'character varying'
    }

    // TC5 (store-team-memberships, updated by task optimistic-locking: version)
    def "team_member has exactly the columns of a membership and nothing else"() {
        when:
        List<String> columns = jdbcTemplate.queryForList('''
                select column_name
                from information_schema.columns
                where table_schema = current_schema() and table_name = 'team_member'
                ''', String).sort()

        then:
        columns == ['id', 'joined_at', 'team_id', 'user_id', 'version']
    }

    // TC8 (updated by task optimistic-locking: version)
    def "token has exactly the columns of a stored Team token and nothing else"() {
        when:
        List<String> columns = jdbcTemplate.queryForList('''
                select column_name
                from information_schema.columns
                where table_schema = current_schema() and table_name = 'token'
                ''', String).sort()

        then:
        columns == ['created_at', 'created_by', 'id', 'name', 'prefix', 'revoked_at', 'secret_hash', 'team_id', 'version']
    }

    // TC7 (task store-data)
    def "The schema has none of the dropped label and setting tables, and the 3 data owners have a non-null jsonb data column"() {
        when:
        List<String> existing = jdbcTemplate.queryForList("""
                select table_name
                from information_schema.tables
                where table_schema = current_schema() and table_name in (${DROPPED_TABLES.collect { "'" + it + "'" }.join(', ')})
                """.toString(), String).sort()
        List<String> dataColumns = jdbcTemplate.queryForList('''
                select table_name
                from information_schema.columns
                where table_schema = current_schema() and column_name = 'data'
                  and data_type = 'jsonb' and is_nullable = 'NO'
                ''', String).sort()

        then: 'none of the 7 dropped tables is there'
        existing == []

        and: 'build, deployment and build_template each have data, jsonb and not null'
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

    // TC4 (updated by task 02-spring-session-jdbc: spring_session and spring_session_attributes; by task filter-builds-by-data: the index on build.data; by task optimistic-locking: version; by task filter-deployments-by-data: the index on deployment.data)
    def "The application tables, their columns and indexes are named as the schema says"() {
        when:
        List<Map<String, Object>> columnRows = jdbcTemplate.queryForList("""
                select c.table_name as table_name, c.column_name as column_name
                from information_schema.columns c
                join information_schema.tables t
                  on t.table_schema = c.table_schema and t.table_name = c.table_name
                where c.table_schema = current_schema()
                  and t.table_type = 'BASE TABLE'
                  and c.table_name <> 'flyway_schema_history'
                """)
        List<Map<String, Object>> indexRows = jdbcTemplate.queryForList('''
                select i.tablename as table_name, i.indexname as index_name
                from pg_indexes i
                where i.schemaname = current_schema()
                  and i.tablename <> 'flyway_schema_history'
                  and not exists (select 1 from pg_constraint k
                                  where k.contype = 'p' and k.conname = i.indexname
                                    and k.connamespace = (select oid from pg_namespace where nspname = current_schema()))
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
}
