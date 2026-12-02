package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.api.BaseRestSpec
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

/** Names are free text, so the paths that read them back must reach the controllers as before Spring Security (#68). */
class UrlFirewallSpec extends BaseRestSpec {

    // TC8 (guard)
    def "A branch with an encoded %, ; or . reads back through its path"() {
        given:
        restTemplate.postForEntity("${baseUrl()}/build-numbers/next", [project: 'probe', branch: branch], Map)

        when:
        ResponseEntity<Map> current = restTemplate.getForEntity(URI.create("${baseUrl()}/build-numbers/current/probe/${encoded}"), Map)

        then:
        current.statusCode == HttpStatus.OK
        current.body.branch == branch
        current.body.number == 1

        where:
        branch  | encoded
        '50%off' | '50%25off'
        'a;b'    | 'a%3Bb'
        'a.b'    | 'a%2Eb'
    }
}
