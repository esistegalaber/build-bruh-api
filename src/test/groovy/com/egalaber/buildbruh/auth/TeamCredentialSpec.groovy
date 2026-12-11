package com.egalaber.buildbruh.auth

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import com.egalaber.buildbruh.api.BaseRestSpec
import com.egalaber.buildbruh.auth.domain.Team
import com.egalaber.buildbruh.auth.domain.User
import com.egalaber.buildbruh.auth.service.CreatedToken
import com.egalaber.buildbruh.auth.service.TeamService
import com.egalaber.buildbruh.auth.service.TokenService
import com.egalaber.buildbruh.auth.service.UserService
import groovy.json.JsonSlurper
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.ResponseEntity

/**
 * A Team's token on /api/v1: what it opens, what is refused with which 401, and what is logged (without the secret).
 * The client of BaseRestSpec sends the test token by default; these specs name their credential themselves.
 */
class TeamCredentialSpec extends BaseRestSpec {

    @Autowired
    TokenService tokens

    @Autowired
    TeamService teams

    @Autowired
    UserService users

    private CapturedLog log
    private Level levelBefore

    def setup() {
        log = CapturedLog.attach()
        Logger api = (Logger) LoggerFactory.getLogger('com.egalaber')
        levelBefore = api.level
        api.level = Level.DEBUG
    }

    def cleanup() {
        ((Logger) LoggerFactory.getLogger('com.egalaber')).level = levelBefore
        log.detach()
    }

    // TC1
    def "An active token opens GET and POST on /api/v1"() {
        given:
        CreatedToken token = tokenOf('acme', 10L)

        when:
        ResponseEntity<String> get = send(HttpMethod.GET, '/projects', 'Bearer ' + token.secret())
        // acme has no data of its own, so the POST is one that needs none: it counts a new project/branch
        ResponseEntity<String> post = send(HttpMethod.POST, '/build-numbers/next', 'Bearer ' + token.secret(),
                '{"project": "acme-app", "branch": "main"}')

        then:
        get.statusCode.value() == 200
        post.statusCode.value() == 200
    }

    // TC3
    def "GET /api/v1/projects with #credential answers 401 with key unauthorized and the reason, never the secret"() {
        given:
        String secret = 'bruh_unknownsecretunknownsecretunknownsecret0'

        when:
        ResponseEntity<String> response = send(HttpMethod.GET, '/projects', authorization(credential, secret))

        then:
        response.statusCode.value() == 401
        Map body = new JsonSlurper().parseText(response.body) as Map
        body.key == 'unauthorized'
        reasons.any { (body.message as String).contains(it) }
        !response.body.contains(secret)

        where:
        credential               | reasons
        'no credential'          | ['No credential']
        'an unknown token'       | ['Unknown or revoked token']
        'a revoked token'        | ['Unknown or revoked token']
        'a Basic authorization'  | ['Not a Bearer token']
        'a Bearer without value' | ['Not a Bearer token', 'Unknown or revoked token']
    }

    // TC7 (guard), updated by task api-on-released-contract: the contract and Swagger UI are not served any more
    def "Without credentials the sign-in user answers an empty 401 and health answers 200, the contract and Swagger UI no 200"() {
        when:
        ResponseEntity<String> user = getOutside('/api/auth/user')
        ResponseEntity<String> liveness = getOutside('/actuator/health/liveness')
        ResponseEntity<String> contract = getOutside('/openapi/build-bruh-api.yaml')
        ResponseEntity<String> swagger = getOutside('/swagger-ui/index.html')

        then:
        user.statusCode.value() == 401
        !user.body
        liveness.statusCode.value() == 200
        contract.statusCode.value() != 200
        swagger.statusCode.value() != 200
    }

    // TC9
    def "An unknown token's refusal logs one DEBUG line with reason, method and path, and no line has the secret"() {
        given:
        String secret = 'bruh_unknownsecretunknownsecretunknownsecret0'

        when:
        ResponseEntity<String> response = send(HttpMethod.GET, '/projects', 'Bearer ' + secret)

        then:
        response.statusCode.value() == 401
        List<String> refusals = log.messages(Level.DEBUG).findAll { it.startsWith('Unauthorized:') }
        refusals.size() == 1
        refusals[0].contains('Unknown or revoked token')
        refusals[0].contains('GET')
        refusals[0].contains('/api/v1/projects')
        !log.everything().contains(secret)
    }

    private CreatedToken tokenOf(String login, long organisationId) {
        User creator = users.signedIn('github', '1', 'octocat', 'The Octocat', null)
        Team team = teams.seen('github', String.valueOf(organisationId), login, null)
        tokens.create(team, creator, 'CI')
    }

    /** The Authorization header (or none) that makes the credential named by the feature, null for no header. */
    private String authorization(String credential, String unknownSecret) {
        switch (credential) {
            case 'an unknown token': return 'Bearer ' + unknownSecret
            case 'a revoked token':
                CreatedToken revoked = tokenOf('acme', 10L)
                tokens.revoke(revoked.token())
                return 'Bearer ' + revoked.secret()
            case 'a Basic authorization': return 'Basic dXNlcjpwYXNz'
            case 'a Bearer without value': return 'Bearer'
            default: return null
        }
    }

    /** A request to /api/v1 + path with only this Authorization header (none if null). */
    private ResponseEntity<String> send(HttpMethod method, String path, String authorization, String json = null) {
        exchange(method, baseUrl() + path, authorization, json)
    }

    /** A request without credentials to a path outside /api/v1. */
    private ResponseEntity<String> getOutside(String path) {
        exchange(HttpMethod.GET, "http://localhost:${port}${path}".toString(), null)
    }

    private ResponseEntity<String> exchange(HttpMethod method, String url, String authorization, String json = null) {
        HttpHeaders headers = new HttpHeaders()
        if (authorization) {
            headers.set('Authorization', authorization)
        }
        if (json) {
            headers.set('Content-Type', 'application/json')
        }
        anonymous().exchange(url, method, new HttpEntity<>(json, headers), String)
    }
}
