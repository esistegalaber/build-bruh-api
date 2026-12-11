package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockBitbucket.AVATAR_URL
import static com.egalaber.buildbruh.auth.MockBitbucket.DISPLAY_NAME
import static com.egalaber.buildbruh.auth.MockBitbucket.USER_UUID

import java.net.http.HttpResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/** Sign in with Bitbucket Cloud through the API, against the mock Bitbucket. It relies on the empty state of BaseBitbucketSignInSpec. */
class BitbucketSignInSpec extends BaseBitbucketSignInSpec {

    @Autowired
    JdbcTemplate jdbc

    // TC1
    def "The Bitbucket sign-in flow sends the browser to Bitbucket and back signed in to the success address"() {
        when: 'the sign-in is started'
        Started started = startSignIn()

        then: 'the browser is sent to the authorization address of Bitbucket'
        started.response.statusCode() == 302
        started.location().startsWith(MockBitbucket.url('/site/oauth2/authorize'))
        started.state()

        when: 'Bitbucket sends the browser back with a code'
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")

        then: 'the browser goes on to the success address'
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/home')

        and: 'with a session'
        String cookie = response.headers().allValues('Set-Cookie').find { it.startsWith('JSESSIONID=') }?.split(';')?.first()
        cookie
        send('GET', '/api/auth/user', cookie, null).statusCode() == 200
    }

    // TC2
    def "A Bitbucket sign-in whose token request Bitbucket refuses redirects to the failure address, without a session"() {
        given:
        Started started = startSignIn()
        MockBitbucket.tokenEndpointFails()

        when:
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/login?error')

        and:
        send('GET', '/api/auth/user', started.sessionCookie, null).statusCode() == 401
    }

    // TC3
    def "The signed-in Bitbucket user is served with the personal workspace as login, and stored with the provider bitbucket and the uuid"() {
        given: 'the user has the personal workspace jo (her nickname is another)'
        String cookie = signedInCookie()

        when:
        HttpResponse<String> response = send('GET', '/api/auth/user', cookie, null)

        then:
        response.statusCode() == 200
        Map user = json(response)
        user.provider == 'bitbucket'
        user.login == 'jo'
        user.name == DISPLAY_NAME
        user.avatarUrl == AVATAR_URL

        and:
        List<Map<String, Object>> rows = jdbc.queryForList(
                'select provider, provider_user_id::text as provider_user_id from app_user')
        rows.size() == 1
        rows.first().provider == 'bitbucket'
        rows.first().provider_user_id == USER_UUID
    }
}
