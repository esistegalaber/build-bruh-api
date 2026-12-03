package com.egalaber.buildbruh

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

class SchemaNamesSpec extends BaseBuildBruhSpec {

    /** Every application table with its columns (sorted); as Flyway creates them. */
    private static final Map<String, List<String>> COLUMNS = [
            app_user                      : ['avatar_url', 'created_at', 'id', 'last_sign_in_at', 'login', 'name', 'provider',
                                             'provider_user_id'],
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
            setting                       : ['setting_key', 'setting_value'],
            team                          : ['avatar_url', 'created_at', 'id', 'login', 'provider', 'provider_id'],
            team_member                   : ['id', 'joined_at', 'team_id', 'user_id'],
            token                         : ['created_at', 'created_by', 'id', 'name', 'prefix', 'revoked_at', 'secret_hash',
                                             'team_id']
    ]

    /** Every index that isn't a primary key, by table (the primary keys are named <table>_pkey). */
    private static final Map<String, List<String>> INDEXES = [
            app_user                      : ['unq_app_user_provider_user'],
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
            server                        : ['unq_server_name'],
            team                          : ['unq_team_provider_id'],
            team_member                   : ['unq_team_member_team_user'],
            token                         : ['unq_token_secret_hash']
    ]

    @Autowired
    JdbcTemplate jdbcTemplate

    // TC5
    def "app_user has exactly the columns of a stored GitHub user and nothing else"() {
        when:
        List<String> columns = jdbcTemplate.queryForList('''
                select column_name
                from information_schema.columns
                where table_schema = current_schema() and table_name = 'app_user'
                ''', String).sort()

        then:
        columns == ['avatar_url', 'created_at', 'id', 'last_sign_in_at', 'login', 'name', 'provider', 'provider_user_id']
    }

    // TC5 (store-teams)
    def "team has exactly the columns of a stored organisation and nothing else"() {
        when:
        List<String> columns = jdbcTemplate.queryForList('''
                select column_name
                from information_schema.columns
                where table_schema = current_schema() and table_name = 'team'
                ''', String).sort()

        then:
        columns == ['avatar_url', 'created_at', 'id', 'login', 'provider', 'provider_id']
    }

    // TC5 (store-team-memberships)
    def "team_member has exactly the columns of a membership and nothing else"() {
        when:
        List<String> columns = jdbcTemplate.queryForList('''
                select column_name
                from information_schema.columns
                where table_schema = current_schema() and table_name = 'team_member'
                ''', String).sort()

        then:
        columns == ['id', 'joined_at', 'team_id', 'user_id']
    }

    // TC8
    def "token has exactly the columns of a stored Team token and nothing else"() {
        when:
        List<String> columns = jdbcTemplate.queryForList('''
                select column_name
                from information_schema.columns
                where table_schema = current_schema() and table_name = 'token'
                ''', String).sort()

        then:
        columns == ['created_at', 'created_by', 'id', 'name', 'prefix', 'revoked_at', 'secret_hash', 'team_id']
    }

    // TC4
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
}
