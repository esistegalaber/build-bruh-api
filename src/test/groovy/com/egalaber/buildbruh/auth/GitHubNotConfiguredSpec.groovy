package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.api.BaseRestSpec
import groovy.transform.TypeChecked
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

/** Without a GitHub client ID the API starts and works as before; only GitHub sign-in is unavailable (#68). */
class GitHubNotConfiguredSpec extends BaseRestSpec {

    @Override
    @TypeChecked
    void buildBruhState() {
        testTeam().build('backend', 'main', 1)
        otherTeam()
    }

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

    // TC5 of serve-signed-in-user
    def "Without a GitHub client ID /api/auth/user answers an empty 401 and no redirect"() {
        given:
        HttpClient browser = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build()

        when:
        HttpResponse<String> response = browser.send(
                HttpRequest.newBuilder(URI.create("http://localhost:${port}/api/auth/user")).GET().build(),
                HttpResponse.BodyHandlers.ofString())

        then:
        response.statusCode() == 401
        response.body() == ''
        response.headers().firstValue('Location').isEmpty()
    }
}
