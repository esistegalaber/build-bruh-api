package com.egalaber.buildbruh.auth

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.spi.ILoggingEvent

import java.net.http.HttpResponse

import static com.egalaber.buildbruh.auth.MockGitHub.ACCESS_TOKEN
import static com.egalaber.buildbruh.auth.MockGitHub.AVATAR_URL
import static com.egalaber.buildbruh.auth.MockGitHub.CLIENT_ID
import static com.egalaber.buildbruh.auth.MockGitHub.CLIENT_SECRET
import static com.egalaber.buildbruh.auth.MockGitHub.EMAIL
import static com.egalaber.buildbruh.auth.MockGitHub.REDIRECT_URI

/** Sign in with GitHub through the API, against the mock GitHub (#68). */
class GitHubSignInSpec extends BaseGitHubSignInSpec {

    // TC1
    def "The sign-in start URL sends the browser to GitHub's authorization address"() {
        when:
        Started started = startSignIn()

        then:
        started.response.statusCode() == 302
        started.location().startsWith(MockGitHub.url('/login/oauth/authorize'))
        started.query('client_id') == CLIENT_ID
        started.query('redirect_uri') == REDIRECT_URI
        started.state()
    }

    // TC2
    def "A successful sign-in redirects to /home and logs who signed in, without secrets"() {
        given:
        Started started = startSignIn()

        when:
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/home')

        and:
        List<ILoggingEvent> lines = log.authLines(Level.INFO)
        lines.size() == 1
        String line = lines.first().formattedMessage
        line.contains('id=1')
        line.contains('login=octocat')
        line.contains('name=The Octocat')
        line ==~ /.*attributes=\[.*avatar_url.*email.*\].*/
        !line.contains(AVATAR_URL)

        and:
        !log.everything().contains(ACCESS_TOKEN)
        !log.everything().contains(CLIENT_SECRET)
        !log.everything().contains(EMAIL)
    }

    // TC3
    def "A cancelled sign-in redirects to /login?error and logs the reason as a warning"() {
        given:
        Started started = startSignIn()

        when:
        HttpResponse<String> response = callback(started, "error=access_denied&state=${started.state()}")

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/login?error')

        and:
        List<ILoggingEvent> warnings = log.authLines(Level.WARN)
        warnings.any { it.formattedMessage.contains('access_denied') }
        warnings.every { it.throwableProxy == null }
        log.authLines(Level.INFO).isEmpty()

        and:
        !log.everything().contains(CLIENT_SECRET)
    }

    // TC4
    def "A sign-in that fails at GitHub redirects to /login?error and logs the reason as a warning"() {
        given:
        Started started = startSignIn()
        MockGitHub.tokenEndpointFails()

        when:
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/login?error')

        and:
        List<ILoggingEvent> warnings = log.authLines(Level.WARN)
        warnings.any { it.formattedMessage.contains('invalid_grant') }
        warnings.every { it.throwableProxy == null }
        log.authLines(Level.INFO).isEmpty()

        and:
        !log.everything().contains(CLIENT_SECRET)
    }
}
