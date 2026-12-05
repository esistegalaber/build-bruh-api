package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockGitHub.organisation

import java.net.http.HttpRequest
import java.net.http.HttpResponse

/** What a session keeps and what a refusal leaves out, on /api/v1 with the mock GitHub. */
class TeamSessionEdgeSpec extends BaseGitHubSignInSpec {

    def setup() {
        MockGitHub.organisationsAre([organisation('acme', 10L, null)])
    }

    def "The session still is the sign-in after /api/v1 acted for a Team: the user endpoint knows the user"() {
        given:
        String cookie = signIn()

        when:
        HttpResponse<String> api = get('/api/v1/projects', cookie, ['X-Build-Bruh-Team': 'acme'])
        HttpResponse<String> user = get('/api/auth/user', cookie, [:])

        then:
        api.statusCode() == 200
        user.statusCode() == 200
        user.body().contains('octocat')
    }

    def "A request with a path parameter on /api/v1 is not let through without a credential"() {
        when:
        HttpResponse<String> response = get('/api/v1;x=1/projects', null, [:])

        then:
        response.statusCode() == 401
    }

    def "The session of a user who is not stored any more answers 401"() {
        given:
        String cookie = signIn()
        baseJdbc.update('delete from team_member')
        baseJdbc.update('delete from app_user')

        when:
        HttpResponse<String> response = get('/api/v1/projects', cookie, ['X-Build-Bruh-Team': 'acme'])

        then:
        response.statusCode() == 401
        response.body().contains('unauthorized')
    }

    private String signIn() {
        Started started = startSignIn()
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")
        assert response.statusCode() == 302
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
}
