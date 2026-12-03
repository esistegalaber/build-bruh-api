package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockGitHub.ACCESS_TOKEN
import static com.egalaber.buildbruh.auth.MockGitHub.AVATAR_URL
import static com.egalaber.buildbruh.auth.MockGitHub.CLIENT_SECRET
import static com.egalaber.buildbruh.auth.MockGitHub.organisation

import ch.qos.logback.classic.Level
import groovy.json.JsonSlurper
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

/**
 * The GitHub organisations of the signed-in user come with GET /api/auth/user, as GitHub listed them at sign-in,
 * against the mock GitHub (its /user/orgs stub).
 */
class GitHubOrganisationsSpec extends BaseGitHubSignInSpec {

    static final String WARNING = 'GitHub organisations not read: '
    static final String GITHUB_ERROR_BODY = 'organisations-error-body-from-github'

    /** The scope the operator sets in the environment (see the README), for TC6. */
    @DynamicPropertySource
    static void scope(DynamicPropertyRegistry registry) {
        registry.add('spring.security.oauth2.client.registration.github.scope') { 'read:user,read:org' }
    }

    // TC1
    def "The user's organisations are listed with login and avatar URL only, sorted by login ignoring case"() {
        given:
        MockGitHub.organisationsAre([organisation('zeta-org', 'https://avatars.example/o/2'), organisation('Alpha', null)])

        when:
        HttpResponse<String> response = getUser(signIn())

        then:
        response.statusCode() == 200
        Map body = new JsonSlurper().parseText(response.body()) as Map
        body.organisations == [
                [login: 'octocat', avatarUrl: AVATAR_URL],
                [login: 'Alpha', avatarUrl: null],
                [login: 'zeta-org', avatarUrl: 'https://avatars.example/o/2']]
    }

    // TC2
    def "A user without organisations gets an empty list"() {
        given:
        MockGitHub.organisationsAre([])

        when:
        HttpResponse<String> response = getUser(signIn())

        then:
        response.statusCode() == 200
        Map body = new JsonSlurper().parseText(response.body()) as Map
        body.containsKey('organisations')
        body.organisations == [[login: 'octocat', avatarUrl: AVATAR_URL]]
    }

    // TC3
    def "An error status from GitHub's organisations call doesn't fail the sign-in: empty list and a warning"() {
        given:
        MockGitHub.organisationsFailWith(500)
        Started started = startSignIn()

        when:
        HttpResponse<String> callback = callback(started, "code=abc&state=${started.state()}")

        then:
        callback.statusCode() == 302
        redirectedTo(callback) == apiUrl('/home')

        and:
        HttpResponse<String> response = getUser(sessionCookieOf(started, callback))
        response.statusCode() == 200
        (new JsonSlurper().parseText(response.body()) as Map).organisations == [[login: 'octocat', avatarUrl: AVATAR_URL]]

        and:
        log.authLines(Level.WARN).any { it.formattedMessage == WARNING + '500' }

        and:
        !log.everything().contains(ACCESS_TOKEN)
        !log.everything().contains(CLIENT_SECRET)
        !log.everything().contains(GITHUB_ERROR_BODY)
    }

    // TC4
    def "A dropped connection to GitHub's organisations call doesn't fail the sign-in: empty list and a warning naming the exception"() {
        given:
        MockGitHub.organisationsDropTheConnection()
        Started started = startSignIn()

        when:
        HttpResponse<String> callback = callback(started, "code=abc&state=${started.state()}")

        then:
        callback.statusCode() == 302
        redirectedTo(callback) == apiUrl('/home')

        and:
        HttpResponse<String> response = getUser(sessionCookieOf(started, callback))
        response.statusCode() == 200
        (new JsonSlurper().parseText(response.body()) as Map).organisations == [[login: 'octocat', avatarUrl: AVATAR_URL]]

        and: 'the warning names an exception class, as the status code is named in TC3'
        log.authLines(Level.WARN).any { it.formattedMessage ==~ /\QGitHub organisations not read: \E(\w+\.)*[A-Z]\w*(Exception|Error)/ }

        and:
        !log.everything().contains(ACCESS_TOKEN)
        !log.everything().contains(CLIENT_SECRET)
    }

    // TC5
    def "The organisations are asked for as the signing-in user, with the access token of the sign-in"() {
        when:
        signIn()

        then:
        List requests = MockGitHub.organisationRequests()
        !requests.isEmpty()
        requests.every { it.getHeader('Authorization') == "Bearer ${ACCESS_TOKEN}" }
    }

    // TC6
    def "The redirect to GitHub asks for the scopes read:user and read:org, so private memberships are listed"() {
        when:
        Started started = startSignIn()

        then:
        started.response.statusCode() == 302
        started.query('scope') == 'read:user read:org'
    }

    // TC7
    def "Only GitHub's first page of organisations is read: at most 30, one request, no paging parameters"() {
        given:
        List<Map> thirty = (1..30).collect { organisation(String.format('org-%02d', it), "https://avatars.example/o/${it}".toString()) }
        MockGitHub.organisationsAreWithNextPage(thirty.reverse())

        when:
        HttpResponse<String> response = getUser(signIn())

        then:
        response.statusCode() == 200
        Map body = new JsonSlurper().parseText(response.body()) as Map
        body.organisations*.login == ['octocat'] + thirty*.login

        and:
        List requests = MockGitHub.organisationRequests()
        requests.size() == 1
        requests.first().url == '/user/orgs'
    }

    // TC8
    def "The organisations are the ones read at sign-in: a change at GitHub shows only after the next sign-in"() {
        given:
        MockGitHub.organisationsAre([organisation('Alpha', null)])
        String cookie = signIn()
        MockGitHub.organisationsAre([organisation('Beta', null)])

        when:
        HttpResponse<String> first = getUser(cookie)
        HttpResponse<String> second = getUser(cookie)

        then:
        [first, second].every { it.statusCode() == 200 }
        [first, second].every { (new JsonSlurper().parseText(it.body()) as Map).organisations == [[login: 'octocat', avatarUrl: AVATAR_URL], [login: 'Alpha', avatarUrl: null]] }

        and:
        MockGitHub.organisationRequests().size() == 1
    }

    // TC9
    def "The success line names organisations among the attributes and holds no organisation login"() {
        given:
        MockGitHub.organisationsAre([organisation('Hidden-Org', 'https://avatars.example/o/77')])
        Started started = startSignIn()

        when:
        HttpResponse<String> callback = callback(started, "code=abc&state=${started.state()}")

        then:
        callback.statusCode() == 302

        and:
        List lines = log.authLines(Level.INFO)
        lines.size() == 1
        String line = lines.first().formattedMessage
        line ==~ /.*attributes=\[.*\borganisations\b.*\].*/
        !line.contains('Hidden-Org')
        !line.contains('https://avatars.example/o/77')
    }

    /** Signs in against the mock GitHub and returns the session cookie the browser holds afterwards. */
    private String signIn() {
        Started started = startSignIn()
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")
        assert response.statusCode() == 302
        assert redirectedTo(response) == apiUrl('/home')
        sessionCookieOf(started, response)
    }

    /** Signing in may give the session a new id: the browser keeps the cookie of the latest answer. */
    private static String sessionCookieOf(Started started, HttpResponse<String> callback) {
        callback.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first() ?: started.sessionCookie
    }

    private HttpResponse<String> getUser(String sessionCookie) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(apiUrl('/api/auth/user'))).GET()
        if (sessionCookie) {
            request.header('Cookie', sessionCookie)
        }
        browser.send(request.build(), HttpResponse.BodyHandlers.ofString())
    }
}
