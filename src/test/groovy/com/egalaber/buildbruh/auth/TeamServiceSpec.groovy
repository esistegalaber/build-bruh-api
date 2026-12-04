package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.BaseBuildBruhSpec
import com.egalaber.buildbruh.auth.service.TeamService
import jakarta.persistence.EntityManager
import java.sql.Timestamp
import java.time.Instant
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import spock.lang.Subject

/** Storing a Team per GitHub organisation, against the test database. */
class TeamServiceSpec extends BaseBuildBruhSpec {

    @Subject
    @Autowired
    TeamService teams

    @Autowired
    JdbcTemplate jdbcTemplate

    @Autowired
    EntityManager entityManager

    def setup() {
        // testdata.sql holds the Team test-team of the REST specs' token; these tests count the Teams they make
        // the core rows go first: they belong to the Teams
        ['label_definition_value_style', 'label_definition_allowed_value', 'label_definition', 'setting', 'deployed_builds',
         'deployment_label', 'deployment', 'server', 'build_template_labels', 'build_template', 'build_set_template',
         'build_number', 'build_label', 'build', 'branch', 'project'].each { jdbcTemplate.update("delete from ${it}".toString()) }
        jdbcTemplate.update('delete from token')
        jdbcTemplate.update('delete from team_member')
        jdbcTemplate.update('delete from team')
        jdbcTemplate.update('delete from app_user')
    }

    /** The rows of team as the database holds them: pending changes are flushed first. */
    private List<Map<String, Object>> teamRows() {
        entityManager.flush()
        jdbcTemplate.queryForList('select id, provider, provider_id, login, avatar_url, created_at from team order by id')
    }

    // TC1
    def "seen creates the Team of an organisation the first time"() {
        given:
        Instant before = Instant.now().minusMillis(1)

        when:
        teams.seen('github', 10L, 'acme', 'https://avatars.example/acme')
        Instant after = Instant.now().plusMillis(1)

        and:
        List<Map<String, Object>> rows = teamRows()

        then:
        rows.size() == 1
        rows[0].provider == 'github'
        rows[0].provider_id == 10L
        rows[0].login == 'acme'
        rows[0].avatar_url == 'https://avatars.example/acme'
        rows[0].id != null

        and:
        Instant createdAt = (rows[0].created_at as Timestamp).toInstant()
        !createdAt.isBefore(before)
        !createdAt.isAfter(after)
    }

    // TC2
    def "seen again keeps the id and created-at and overwrites login and avatar"() {
        given:
        teams.seen('github', 10L, 'acme', 'https://avatars.example/acme')
        Map<String, Object> first = teamRows()[0]

        when:
        teams.seen('github', 10L, 'acme-corp', 'https://avatars.example/acme-corp')

        and:
        List<Map<String, Object>> rows = teamRows()

        then:
        rows.size() == 1
        rows[0].id == first.id
        rows[0].created_at == first.created_at
        rows[0].provider == 'github'
        rows[0].provider_id == 10L
        rows[0].login == 'acme-corp'
        rows[0].avatar_url == 'https://avatars.example/acme-corp'
    }

    // TC3
    def "An avatar that is null is stored as null"() {
        when:
        teams.seen('github', 10L, 'acme', null)

        and:
        List<Map<String, Object>> rows = teamRows()

        then:
        rows.size() == 1
        rows[0].login == 'acme'
        rows[0].avatar_url == null
    }

    // TC4
    def "Two provider ids give two Teams, and the same provider and provider id can't be inserted twice"() {
        when:
        teams.seen('github', 10L, 'acme', null)
        teams.seen('github', 11L, 'globex', null)

        then:
        teamRows()*.provider_id == [10L, 11L]

        when:
        jdbcTemplate.update('''
                insert into team (provider, provider_id, login, avatar_url, created_at)
                values ('github', 10, 'impostor', null, now())
                ''')

        then:
        thrown(DataIntegrityViolationException)
    }
}
