package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.BaseBuildBruhSpec
import com.egalaber.buildbruh.auth.domain.User
import com.egalaber.buildbruh.auth.service.MembershipService
import com.egalaber.buildbruh.auth.service.TeamService
import com.egalaber.buildbruh.auth.service.UserService
import groovy.transform.TypeChecked
import jakarta.persistence.EntityManager
import org.springframework.beans.factory.annotation.Autowired
import spock.lang.Subject

/** The edges of keepOnly that MembershipServiceSpec doesn't reach. */
class MembershipServiceKeepOnlySpec extends BaseBuildBruhSpec {

    @Subject
    @Autowired
    MembershipService memberships

    @Autowired
    TeamService teams

    @Autowired
    UserService users

    @Autowired
    EntityManager entityManager

    /** test-team has no members. */
    @Override
    @TypeChecked
    void buildBruhState() {
        team('test-team')
    }

    def "keepOnly with no ids removes every membership of the provider's Teams, and none of another provider's"() {
        given:
        User user = users.signedIn('github', '100', 'octocat', null, null)
        def acme = memberships.join(user, 'github', '10', 'acme', null)
        def other = memberships.join(user, 'other', '10', 'acme', null)

        when:
        memberships.keepOnly(user, 'github', [] as Set)
        entityManager.flush()
        entityManager.clear()

        then:
        !memberships.isMember(user, acme)
        memberships.isMember(user, other)
    }

    def "keepOnly with every joined id removes nothing"() {
        given:
        User user = users.signedIn('github', '100', 'octocat', null, null)
        def acme = memberships.join(user, 'github', '10', 'acme', null)

        when:
        memberships.keepOnly(user, 'github', ['10', '30'] as Set)
        entityManager.flush()
        entityManager.clear()

        then:
        memberships.isMember(user, acme)
    }
}
