package com.egalaber.buildbruh.auth

import org.springframework.http.HttpEntity
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

/** With GitHub configured, every endpoint still answers a client without a session or CSRF token (#68). */
class NothingRequiresSignInSpec extends BaseGitHubSignInSpec {

    // TC6 (guard)
    def "GET, POST, PUT and DELETE on /api/v1 answer without a session or CSRF token"() {
        given:
        String labelUrl = "${baseUrl()}/label-definitions/signin-guard"

        when:
        ResponseEntity<List> get = restTemplate.getForEntity("${baseUrl()}/projects", List)
        ResponseEntity<Map> post = restTemplate.postForEntity("${baseUrl()}/projects/inactive/1", null, Map)
        ResponseEntity<Map> put = restTemplate.exchange(labelUrl, HttpMethod.PUT, new HttpEntity<>([type: 'BOOLEAN']), Map)
        ResponseEntity<Void> delete = restTemplate.exchange(labelUrl, HttpMethod.DELETE, null, Void)

        then:
        get.statusCode == HttpStatus.OK
        get.body.size() > 0
        post.statusCode == HttpStatus.OK
        post.body.active == false
        put.statusCode == HttpStatus.OK
        put.body.definition.type == 'BOOLEAN'
        delete.statusCode == HttpStatus.OK
        restTemplate.getForEntity(labelUrl, Map).statusCode == HttpStatus.NOT_FOUND
    }
}
