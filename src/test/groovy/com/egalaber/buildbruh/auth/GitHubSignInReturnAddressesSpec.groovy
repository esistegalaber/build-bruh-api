package com.egalaber.buildbruh.auth

import org.springframework.test.context.TestPropertySource

import java.net.http.HttpResponse

/** The return addresses after a sign-in are configuration (#68). */
@TestPropertySource(properties = [
        'buildbruh.auth.success-url=http://ui.example/welcome',
        'buildbruh.auth.failure-url=http://ui.example/oops'])
class GitHubSignInReturnAddressesSpec extends BaseGitHubSignInSpec {

    // TC5
    def "A successful sign-in redirects to the configured success address"() {
        given:
        Started started = startSignIn()

        when:
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")

        then:
        response.statusCode() == 302
        redirectedTo(response) == 'http://ui.example/welcome'
    }

    // TC5
    def "A cancelled sign-in redirects to the configured failure address"() {
        given:
        Started started = startSignIn()

        when:
        HttpResponse<String> response = callback(started, "error=access_denied&state=${started.state()}")

        then:
        response.statusCode() == 302
        redirectedTo(response) == 'http://ui.example/oops'
    }
}
