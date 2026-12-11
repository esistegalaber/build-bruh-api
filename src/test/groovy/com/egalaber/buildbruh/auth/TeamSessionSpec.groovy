package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockGitHub.organisation

import groovy.json.JsonSlurper
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/**
 * A signed-in session on /api/v1 needs X-Build-Bruh-Team naming one of its organisations (acme id 10, beta id 20,
 * besides the user's own account), against the mock GitHub.
 */
class TeamSessionSpec extends BaseGitHubSignInSpec {

    @Autowired
    JdbcTemplate jdbc

    def setup() {
        MockGitHub.organisationsAre([organisation('acme', 10L, null), organisation('beta', 20L, null)])
    }

    // TC4
    def "A session with X-Build-Bruh-Team ACME answers 200, and the user is a member of acme's Team, made at sign-in"() {
        given:
        String cookie = signIn()
        assert teamsOf(10L) == 1

        when:
        HttpResponse<String> response = get('/api/v1/projects', cookie, ['X-Build-Bruh-Team': 'ACME'])

        then:
        response.statusCode() == 200
        jdbc.queryForList('''
                select u.login from team_member m
                join app_user u on u.id = m.user_id
                join team t on t.id = m.team_id
                where t.provider = 'github' and t.provider_id = '10'
                ''', String) == ['octocat']
        teamsOf(10L) == 1
    }

    // TC5
    def "A session without X-Build-Bruh-Team answers 401 with key unauthorized and the reason"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> response = get('/api/v1/projects', cookie, [:])

        then:
        response.statusCode() == 401
        Map body = json(response)
        body.key == 'unauthorized'
        (body.message as String).contains('X-Build-Bruh-Team is missing')
    }

    // TC5
    def "A session naming a Team it is not in answers 401 with the reason, and no Team is made"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> response = get('/api/v1/projects', cookie, ['X-Build-Bruh-Team': 'zeta'])

        then:
        response.statusCode() == 401
        Map body = json(response)
        body.key == 'unauthorized'
        (body.message as String).contains('Not a member of Team zeta')
        jdbc.queryForObject("select count(*) from team where login = 'zeta'", Integer) == 0
    }

    // TC6
    def "A session with X-Build-Bruh-Team acme and an unknown Bearer token answers 401: the token decides alone"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> response = get('/api/v1/projects', cookie,
                ['X-Build-Bruh-Team': 'acme', 'Authorization': 'Bearer bruh_unknownsecretunknownsecretunknownsecret0'])

        then:
        response.statusCode() == 401
        json(response).key == 'unauthorized'
    }

    private int teamsOf(long organisationId) {
        jdbc.queryForObject("select count(*) from team where provider = 'github' and provider_id::text = ?", Integer, String.valueOf(organisationId))
    }

    /** Signs in against the mock GitHub and returns the session cookie. */
    private String signIn() {
        Started started = startSignIn()
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")
        assert response.statusCode() == 302
        // Signing in gives the session a new id: the browser keeps the cookie of the latest answer
        response.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first() ?: started.sessionCookie
    }

    private HttpResponse<String> get(String path, String cookie, Map<String, String> headers) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(apiUrl(path))).GET()
        if (cookie) {
            request.header('Cookie', cookie)
        }
        headers.each { name, value -> request.header(name, value) }
        browser.send(request.build(), HttpResponse.BodyHandlers.ofString())
    }

    private static Map json(HttpResponse<String> response) {
        new JsonSlurper().parseText(response.body()) as Map
    }
}
