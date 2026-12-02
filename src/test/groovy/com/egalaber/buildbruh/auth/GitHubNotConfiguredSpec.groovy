package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.api.BaseRestSpec
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

/** Without a GitHub client ID the API starts and works as before; only GitHub sign-in is unavailable (#68). */
class GitHubNotConfiguredSpec extends BaseRestSpec {

    // TC7 (guard)
    def "Without a GitHub client ID /api/v1 works and the sign-in start URL answers 404"() {
        when:
        ResponseEntity<List> projects = restTemplate.getForEntity("${baseUrl()}/projects", List)
        ResponseEntity<String> start = restTemplate.getForEntity(
                "http://localhost:${port}/api/auth/oauth2/authorization/github", String)

        then:
        projects.statusCode == HttpStatus.OK
        projects.body.size() > 0
        start.statusCode == HttpStatus.NOT_FOUND
    }
}
