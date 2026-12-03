package com.egalaber.buildbruh

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

class CleanSchemaSpec extends BaseBuildBruhSpec {

    @Autowired
    JdbcTemplate jdbcTemplate

    // TC4 (guard): runs unconditionally, on PostgreSQL 18 only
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
