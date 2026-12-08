package com.egalaber.buildbruh.auth

import groovy.json.JsonSlurper
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

/** GitHub and GitLab both configured: the GitHub sign-in works as before, against the mock GitHub. */
class GitHubAndGitLabSignInSpec extends BaseGitHubSignInSpec {

    @DynamicPropertySource
    static void gitLabIsConfigured(DynamicPropertyRegistry registry) {
        MockGitLab.configure(registry)
    }

    // TC11 (guard)
    def "With GitLab configured too, a GitHub sign-in redirects to /home and serves the GitHub user"() {
        given:
        Started started = startSignIn()

        when:
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/home')

        and: 'the user is the GitHub user, with the Solo-Team and the organisation of GitHub'
        String cookie = response.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first()
        HttpResponse<String> user = browser.send(
                HttpRequest.newBuilder(URI.create(apiUrl('/api/auth/user'))).header('Cookie', cookie).GET().build(),
                HttpResponse.BodyHandlers.ofString())
        user.statusCode() == 200
        Map body = new JsonSlurper().parseText(user.body()) as Map
        body.provider == 'github'
        body.login == 'octocat'
        (body.organisations as List<Map>)*.login == ['octocat', MockGitHub.ORGANISATION_LOGIN]
    }
}
