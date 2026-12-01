package com.egalaber.buildbruh

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

class CleanSchemaSpec extends BaseBuildBruhSpec {

    @Autowired
    JdbcTemplate jdbcTemplate

    // TC5 (a collation's name starts with its character set's name, on both databases)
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
}
