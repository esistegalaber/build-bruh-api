package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.BaseBuildBruhSpec
import com.egalaber.buildbruh.auth.domain.Team
import com.egalaber.buildbruh.auth.domain.User
import com.egalaber.buildbruh.auth.service.CreatedToken
import com.egalaber.buildbruh.auth.service.TeamService
import com.egalaber.buildbruh.auth.service.TokenService
import com.egalaber.buildbruh.auth.service.UserService
import jakarta.persistence.EntityManager
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.sql.Timestamp
import java.time.Instant
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import spock.lang.Subject

/** Storing a Team's tokens, their secrets only as a hash, against the test database. */
class TokenServiceSpec extends BaseBuildBruhSpec {

    @Subject
    @Autowired
    TokenService tokens

    @Autowired
    TeamService teams

    @Autowired
    UserService users

    @Autowired
    JdbcTemplate jdbcTemplate

    @Autowired
    EntityManager entityManager

    private Team team
    private User user

    def setup() {
        // testdata.sql holds a test token, Team and user for the REST specs; these tests count the rows they make
        // the core rows go first: they belong to the Teams
        ['label_definition_value_style', 'label_definition_allowed_value', 'label_definition', 'setting', 'deployed_builds',
         'deployment_label', 'deployment', 'server', 'build_template_labels', 'build_template', 'build_set_template',
         'build_number', 'build_label', 'build', 'branch', 'project'].each { jdbcTemplate.update("delete from ${it}".toString()) }
        jdbcTemplate.update('delete from token')
        jdbcTemplate.update('delete from team_member')
        jdbcTemplate.update('delete from team')
        jdbcTemplate.update('delete from app_user')
        team = teams.seen('github', 10L, 'acme', null)
        user = users.signedIn('github', 100L, 'octocat', 'Octo Cat', null)
    }

    /** The rows of token as the database holds them: pending changes are flushed first. */
    private List<Map<String, Object>> tokenRows() {
        entityManager.flush()
        jdbcTemplate.queryForList('''
                select id, team_id, name, prefix, secret_hash, created_by, created_at, revoked_at
                from token order by id
                ''')
    }

    private static String sha256Hex(String secret) {
        HexFormat.of().formatHex(MessageDigest.getInstance('SHA-256').digest(secret.getBytes(StandardCharsets.UTF_8)))
    }

    // TC1
    def "create hands out a secret and stores one row for the Team, the creator and the name"() {
        given:
        Instant before = Instant.now().minusMillis(1)

        when:
        CreatedToken created = tokens.create(team, user, 'CI')
        Instant after = Instant.now().plusMillis(1)
        String secret = created.secret()

        and:
        List<Map<String, Object>> rows = tokenRows()

        then:
        secret ==~ /bruh_[A-Za-z0-9_-]{43}/

        and:
        rows.size() == 1
        rows[0].team_id == team.id
        rows[0].created_by == user.id
        rows[0].name == 'CI'
        rows[0].prefix == secret.substring(5, 13)
        rows[0].revoked_at == null

        and:
        Instant createdAt = (rows[0].created_at as Timestamp).toInstant()
        !createdAt.isBefore(before)
        !createdAt.isAfter(after)
    }

    // TC2
    def "The secret is stored nowhere, only its SHA-256 as hex"() {
        when:
        String secret = tokens.create(team, user, 'CI').secret()
        List<Map<String, Object>> rows = tokenRows()

        then:
        rows.size() == 1
        rows[0].secret_hash == sha256Hex(secret)
        rows[0].values().every { it == null || !it.toString().contains(secret) }
    }

    // TC3
    def "Two tokens get different secrets and different hashes"() {
        when:
        String first = tokens.create(team, user, 'CI').secret()
        String second = tokens.create(team, user, 'CI').secret()
        List<Map<String, Object>> rows = tokenRows()

        then:
        first != second
        rows.size() == 2
        rows[0].secret_hash != rows[1].secret_hash
    }

    // TC4
    def "active finds the token of its secret, and nothing for an unknown, null or blank secret"() {
        given:
        CreatedToken created = tokens.create(team, user, 'CI')

        expect:
        tokens.active(created.secret()).get().id == created.token().id
        tokens.active('bruh_' + 'A' * 43).isEmpty()
        tokens.active(null).isEmpty()
        tokens.active('').isEmpty()
    }

    // TC5
    def "revoke ends the token's activity and sets the time once"() {
        given:
        CreatedToken created = tokens.create(team, user, 'CI')
        Instant before = Instant.now().minusMillis(1)

        when:
        tokens.revoke(created.token())
        Instant after = Instant.now().plusMillis(1)
        List<Map<String, Object>> rows = tokenRows()

        then:
        tokens.active(created.secret()).isEmpty()
        rows.size() == 1
        Instant revokedAt = (rows[0].revoked_at as Timestamp).toInstant()
        !revokedAt.isBefore(before)
        !revokedAt.isAfter(after)

        when:
        sleep(20)
        tokens.revoke(created.token())
        List<Map<String, Object>> again = tokenRows()

        then:
        again[0].revoked_at == rows[0].revoked_at
    }

    // TC6
    def "byTeam lists the Team's tokens newest first, revoked ones included"() {
        given:
        Team other = teams.seen('github', 11L, 'globex', null)
        CreatedToken oldest = tokens.create(team, user, 'first')
        CreatedToken newest = tokens.create(team, user, 'second')
        tokens.create(other, user, 'elsewhere')
        tokens.revoke(oldest.token())

        when:
        def listed = tokens.byTeam(team)

        then:
        listed*.id == [newest.token().id, oldest.token().id]
    }

    // TC7
    def "A second row with the same secret hash can't be inserted"() {
        given:
        tokens.create(team, user, 'CI')
        Map<String, Object> row = tokenRows()[0]

        when:
        jdbcTemplate.update('''
                insert into token (team_id, name, prefix, secret_hash, created_by, created_at)
                values (?, 'copy', 'copycopy', ?, ?, now())
                ''', team.id, row.secret_hash, user.id)

        then:
        thrown(DataIntegrityViolationException)
    }
}
