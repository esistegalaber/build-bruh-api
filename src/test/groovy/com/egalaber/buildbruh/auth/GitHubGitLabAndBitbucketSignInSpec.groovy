package com.egalaber.buildbruh.auth

import groovy.json.JsonSlurper
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

/**
 * GitHub, GitLab and Bitbucket all configured: the GitHub and the GitLab sign-in work as before, against the mock
 * GitHub and the mock GitLab, also for users and Teams that were stored before the provider ids became text. It
 * relies on the empty state of BaseGitHubSignInSpec.
 */
class GitHubGitLabAndBitbucketSignInSpec extends BaseGitHubSignInSpec {

    @Autowired
    JdbcTemplate jdbc

    @DynamicPropertySource
    static void gitLabAndBitbucketAreConfigured(DynamicPropertyRegistry registry) {
        MockGitLab.configure(registry)
        MockBitbucket.configure(registry)
    }

    def setup() {
        MockGitLab.reset()
        MockBitbucket.reset()
    }

    // TC10 (guard)
    def "With Bitbucket configured too, the GitHub and the GitLab sign-in redirect to /home and serve their users"() {
        when: 'a GitHub sign-in runs'
        String githubCookie = signInWithGitHub()

        then: 'the user is the GitHub user, with the Solo-Team and the organisation of GitHub'
        Map github = user(githubCookie)
        github.provider == 'github'
        github.login == 'octocat'
        (github.organisations as List<Map>)*.login == ['octocat', MockGitHub.ORGANISATION_LOGIN]

        when: 'a GitLab sign-in runs'
        String gitlabCookie = signInWithGitLab()

        then: 'the user is the GitLab user, with the namespace and the groups of GitLab'
        Map gitlab = user(gitlabCookie)
        gitlab.provider == 'gitlab'
        gitlab.login == MockGitLab.USERNAME
        (gitlab.organisations as List<Map>)*.login == [MockGitLab.USERNAME, 'acme', 'beta']
    }

    // TC11 (guard)
    def "Users and Teams stored before sign in again as the same rows and Teams, and gain no duplicate"() {
        given: 'a GitHub user and a GitLab user, with their Teams and memberships, as an earlier sign-in left them'
        jdbc.update("""
                insert into app_user (provider, provider_user_id, login, created_at, last_sign_in_at)
                values ('github', '1', 'octocat-before', now(), now()), ('gitlab', '42', 'tanuki-before', now(), now())
                """)
        jdbc.update("""
                insert into team (provider, provider_id, login, created_at)
                values ('github', '1', 'octocat-before', now()), ('github', '10', 'acme-corp-before', now()),
                       ('gitlab', '500', 'tanuki-before', now()), ('gitlab', '7', 'acme-before', now()),
                       ('gitlab', '8', 'beta-before', now())
                """)
        jdbc.update("""
                insert into team_member (team_id, user_id, joined_at)
                select t.id, u.id, now()
                from team t
                join app_user u on u.provider = t.provider
                """)
        MockGitHub.organisationsAre([MockGitHub.organisation(MockGitHub.ORGANISATION_LOGIN, 10L, null)])
        Map before = stored()
        assert before.users.size() == 2
        assert before.teams.size() == 5
        assert before.members.size() == 5

        when:
        signInWithGitHub()
        signInWithGitLab()

        then: 'the same users, Teams and memberships are there, none added'
        Map after = stored()
        after.users*.id == before.users*.id
        after.teams*.id == before.teams*.id
        after.members == before.members

        and: 'with the login the provider says now'
        after.users*.login == ['octocat', MockGitLab.USERNAME]
        after.teams*.login.containsAll(['octocat', MockGitHub.ORGANISATION_LOGIN, MockGitLab.USERNAME, 'acme', 'beta'])
    }

    private Map stored() {
        [users  : jdbc.queryForList('select id, login from app_user order by provider'),
         teams  : jdbc.queryForList('select id, login from team order by id'),
         members: jdbc.queryForList('select id, team_id, user_id from team_member order by id')]
    }

    private Map user(String cookie) {
        HttpResponse<String> response = browser.send(
                HttpRequest.newBuilder(URI.create(apiUrl('/api/auth/user'))).header('Cookie', cookie).GET().build(),
                HttpResponse.BodyHandlers.ofString())
        assert response.statusCode() == 200
        new JsonSlurper().parseText(response.body()) as Map
    }

    /** The whole GitHub sign-in as the browser does it, to /home; returns the session cookie. */
    private String signInWithGitHub() {
        Started started = startSignIn()
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")
        assert response.statusCode() == 302
        assert redirectedTo(response) == apiUrl('/home')
        sessionOf(response, started)
    }

    /** The whole GitLab sign-in, started at its own address and sent back by GitLab to its own callback. */
    private String signInWithGitLab() {
        HttpResponse<String> start = browser.send(
                HttpRequest.newBuilder(URI.create(apiUrl('/api/auth/oauth2/authorization/gitlab'))).GET().build(),
                HttpResponse.BodyHandlers.ofString())
        String cookie = start.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first()
        Started started = new Started(response: start, sessionCookie: cookie)
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(
                apiUrl("/api/auth/login/oauth2/code/gitlab?code=abc&state=${started.state()}"))).GET()
        if (cookie) {
            request.header('Cookie', cookie)
        }
        HttpResponse<String> response = browser.send(request.build(), HttpResponse.BodyHandlers.ofString())
        assert response.statusCode() == 302
        assert redirectedTo(response) == apiUrl('/home')
        sessionOf(response, started)
    }

    /** Signing in gives the session a new id: the browser keeps the cookie of the latest answer. */
    private static String sessionOf(HttpResponse<String> response, Started started) {
        response.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first() ?: started.sessionCookie
    }
}
