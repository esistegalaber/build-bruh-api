package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.BaseBuildBruhSpec
import com.egalaber.buildbruh.auth.domain.Team
import com.egalaber.buildbruh.auth.domain.User
import com.egalaber.buildbruh.auth.service.MembershipService
import com.egalaber.buildbruh.auth.service.TeamService
import com.egalaber.buildbruh.auth.service.UserService
import groovy.transform.TypeChecked
import jakarta.persistence.EntityManager
import java.sql.Timestamp
import java.time.Instant
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import spock.lang.Subject

/** Storing who is a member of which Team, against the test database. */
class MembershipServiceSpec extends BaseBuildBruhSpec {

    @Subject
    @Autowired
    MembershipService memberships

    @Autowired
    TeamService teams

    @Autowired
    UserService users

    @Autowired
    JdbcTemplate jdbcTemplate

    @Autowired
    EntityManager entityManager

    private User user

    /** These tests count the memberships they make: test-team has none. */
    @Override
    @TypeChecked
    void buildBruhState() {
        team('test-team')
    }

    def setup() {
        user = users.signedIn('github', '100', 'octocat', 'Octo Cat', null)
    }

    /** The rows of team_member as the database holds them: pending changes are flushed first. */
    private List<Map<String, Object>> memberRows() {
        entityManager.flush()
        jdbcTemplate.queryForList('select id, team_id, user_id, joined_at from team_member order by id')
    }

    // TC1
    def "join creates the Team and records the user as its member, joined now"() {
        given:
        Instant before = Instant.now().minusMillis(1)

        when:
        Team team = memberships.join(user, 'github', '10', 'acme', 'https://avatars.example/acme')
        Instant after = Instant.now().plusMillis(1)
        List<Map<String, Object>> rows = memberRows()

        then:
        team.providerId == '10'
        teams.byProviderId('github', '10').get().id == team.id
        teams.byProviderId('github', '10').get().login == 'acme'

        and:
        rows.size() == 1
        rows[0].team_id == team.id
        rows[0].user_id == user.id
        Instant joinedAt = (rows[0].joined_at as Timestamp).toInstant()
        !joinedAt.isBefore(before)
        !joinedAt.isAfter(after)

        and:
        memberships.isMember(user, team)
    }

    // TC2
    def "join again records no second membership, keeps the first joined-at and updates the Team's login"() {
        given:
        memberships.join(user, 'github', '10', 'acme', null)
        Map<String, Object> first = memberRows()[0]
        sleep(20)

        when:
        Team team = memberships.join(user, 'github', '10', 'acme-corp', null)
        List<Map<String, Object>> rows = memberRows()

        then:
        rows.size() == 1
        rows[0].id == first.id
        rows[0].joined_at == first.joined_at

        and:
        team.login == 'acme-corp'
        teams.byProviderId('github', '10').get().login == 'acme-corp'
    }

    // TC3
    def "isMember is false for another user of the Team, and for the user of another Team"() {
        given:
        User other = users.signedIn('github', '101', 'hubot', null, null)
        Team acme = memberships.join(user, 'github', '10', 'acme', null)
        Team globex = teams.seen('github', '11', 'globex', null)

        expect:
        memberships.isMember(user, acme)
        !memberships.isMember(other, acme)
        !memberships.isMember(user, globex)
    }

    // TC4
    def "A second row for the same Team and user can't be inserted outside the service"() {
        given:
        Team team = memberships.join(user, 'github', '10', 'acme', null)
        memberRows()

        when:
        jdbcTemplate.update('''
                insert into team_member (team_id, user_id, joined_at)
                values (?, ?, now())
                ''', team.id, user.id)

        then:
        thrown(DataIntegrityViolationException)
    }

    // TC9
    def "keepOnly removes the user's memberships of other organisations and leaves another user's membership of the same Team"() {
        given:
        User other = users.signedIn('github', '101', 'hubot', null, null)
        Team acme = memberships.join(user, 'github', '10', 'acme', null)
        Team globex = memberships.join(user, 'github', '20', 'globex', null)
        memberships.join(other, 'github', '10', 'acme', null)
        memberships.join(other, 'github', '20', 'globex', null)

        when:
        memberships.keepOnly(user, 'github', ['10'] as Set)
        entityManager.flush()
        entityManager.clear()

        then:
        memberships.isMember(user, acme)
        !memberships.isMember(user, globex)

        and:
        memberships.isMember(other, acme)
        memberships.isMember(other, globex)
        memberRows().size() == 3
    }
}
