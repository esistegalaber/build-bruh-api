package com.egalaber.buildbruh

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import spock.lang.IgnoreIf
import spock.lang.Requires

class CleanSchemaSpec extends BaseBuildBruhSpec {

    @Autowired
    JdbcTemplate jdbcTemplate

    // TC5 of #52 (a collation's name starts with its character set's name, on both databases)
    @IgnoreIf({ env.TEST_DB == 'postgresql' })
    def "Every application table uses utf8mb4 with the utf8mb4_unicode_520_ci collation"() {
        when:
        List<Map<String, Object>> tables = jdbcTemplate.queryForList('''
                select t.table_name as table_name, t.table_collation as table_collation,
                       substring_index(t.table_collation, '_', 1) as character_set_name
                from information_schema.tables t
                where t.table_schema = database()
                  and t.table_type = 'BASE TABLE'
                  and t.table_name <> 'flyway_schema_history'
                ''')
        List<String> deviating = tables
                .findAll { it.character_set_name != 'utf8mb4' || it.table_collation != 'utf8mb4_unicode_520_ci' }
                .collect { "${it.table_name}: ${it.character_set_name} / ${it.table_collation}".toString() }

        then:
        !tables.isEmpty()

        and:
        deviating == []
    }

    // TC3 (PostgreSQL only; #52's check above stays on MariaDB and MySQL)
    @Requires({ env.TEST_DB == 'postgresql' })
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
