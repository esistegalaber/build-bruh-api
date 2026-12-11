package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockGitLab.NAMESPACE_ID
import static com.egalaber.buildbruh.auth.MockGitLab.USERNAME
import static com.egalaber.buildbruh.auth.MockGitLab.group

import java.net.http.HttpResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/**
 * The Teams and memberships a GitLab sign-in creates itself, against the mock GitLab: the user is tanuki, whose
 * namespace (the Solo-Team) has the id 500. It relies on the empty state of BaseGitLabSignInSpec: no team_member,
 * team or app_user row exists before a test.
 */
class GitLabSignInTeamsSpec extends BaseGitLabSignInSpec {

    @Autowired
    JdbcTemplate jdbc

    // TC2
    def "Signing in with GitLab creates the Teams of the namespace and of the group and the user's memberships, before any /api/v1 call"() {
        given: 'namespace 500 and the group acme (7)'
        MockGitLab.namespaceIs(USERNAME, NAMESPACE_ID)
        MockGitLab.groupsAre([group('acme', 7L, null)])

        when:
        HttpResponse<String> response = signIn()

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/home')

        and: 'both Teams exist, though no /api/v1 request was made'
        jdbc.queryForList("select provider_id from team where provider = 'gitlab' order by provider_id::bigint", Long) == [7L, 500L]

        and: 'the user is a member of both'
        jdbc.queryForList('''
                select t.provider_id
                from team_member m
                join team t on t.id = m.team_id
                join app_user u on u.id = m.user_id
                where u.provider = 'gitlab' and u.login = ?
                order by t.provider_id::bigint
                ''', Long, USERNAME) == [7L, 500L]
    }
}
