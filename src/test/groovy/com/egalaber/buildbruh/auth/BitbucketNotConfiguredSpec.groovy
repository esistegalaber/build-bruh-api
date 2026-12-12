package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.api.BaseRestSpec
import groovy.transform.TypeChecked
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

/** Without Bitbucket settings the API starts and works as before; only Bitbucket sign-in is unavailable. */
class BitbucketNotConfiguredSpec extends BaseRestSpec {

    @Override
    @TypeChecked
    void buildBruhState() {
        testTeam().build('backend', 'main', 1)
        otherTeam()
    }

    // TC9 (guard)
    def "Without Bitbucket settings /api/v1 works and the Bitbucket sign-in start URL answers 404"() {
        when:
        ResponseEntity<List> projects = restTemplate.getForEntity("${baseUrl()}/projects", List)
        ResponseEntity<String> start = restTemplate.getForEntity(
                "http://localhost:${port}/api/auth/oauth2/authorization/bitbucket", String)

        then:
        projects.statusCode == HttpStatus.OK
        projects.body.size() > 0
        start.statusCode == HttpStatus.NOT_FOUND
    }
}
