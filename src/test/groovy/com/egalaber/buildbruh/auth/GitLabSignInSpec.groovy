package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockGitLab.AVATAR_URL
import static com.egalaber.buildbruh.auth.MockGitLab.CLIENT_ID
import static com.egalaber.buildbruh.auth.MockGitLab.NAME
import static com.egalaber.buildbruh.auth.MockGitLab.REDIRECT_URI
import static com.egalaber.buildbruh.auth.MockGitLab.SCOPE
import static com.egalaber.buildbruh.auth.MockGitLab.USERNAME
import static com.egalaber.buildbruh.auth.MockGitLab.USER_ID

import java.net.http.HttpResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/** Sign in with GitLab.com through the API, against the mock GitLab. It relies on the empty state of BaseGitLabSignInSpec. */
class GitLabSignInSpec extends BaseGitLabSignInSpec {

    @Autowired
    JdbcTemplate jdbc

    // TC1
    def "The GitLab sign-in flow sends the browser to GitLab and back signed in to the success address"() {
        when: 'the sign-in is started'
        Started started = startSignIn()

        then: 'the browser is sent to the authorization address of GitLab with the scope that reads the groups'
        started.response.statusCode() == 302
        started.location().startsWith(MockGitLab.url('/oauth/authorize'))
        started.query('client_id') == CLIENT_ID
        started.query('redirect_uri') == REDIRECT_URI
        started.query('scope') == SCOPE
        started.state()

        when: 'GitLab sends the browser back with a code'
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
    def "A GitLab sign-in whose token request GitLab refuses redirects to the failure address, without a session"() {
        given:
        Started started = startSignIn()
        MockGitLab.tokenEndpointFails()

        when:
        HttpResponse<String> response = callback(started, "code=abc&state=${started.state()}")

        then:
        response.statusCode() == 302
        redirectedTo(response) == apiUrl('/login?error')

        and:
        send('GET', '/api/auth/user', started.sessionCookie, null).statusCode() == 401
    }

    // TC3
    def "The signed-in GitLab user is served with the username as login, and stored with the provider gitlab"() {
        given:
        String cookie = signedInCookie()

        when:
        HttpResponse<String> response = send('GET', '/api/auth/user', cookie, null)

        then:
        response.statusCode() == 200
        Map user = json(response)
        user.provider == 'gitlab'
        user.login == USERNAME
        user.name == NAME
        user.avatarUrl == AVATAR_URL

        and:
        List<Map<String, Object>> rows = jdbc.queryForList(
                'select provider, provider_user_id::text as provider_user_id, login, name, avatar_url from app_user')
        rows.size() == 1
        rows.first().provider == 'gitlab'
        rows.first().provider_user_id == String.valueOf(USER_ID)
        rows.first().login == USERNAME
        rows.first().name == NAME
        rows.first().avatar_url == AVATAR_URL
    }
}
