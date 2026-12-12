package com.egalaber.buildbruh.api.v1.impl

import com.egalaber.buildbruh.api.BaseRestSpec
import com.egalaber.buildbruh.api.model.IBranch
import com.egalaber.buildbruh.api.model.IProject
import groovy.transform.TypeChecked
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

class ProjectEndpointImplSpec extends BaseRestSpec {

    @Override
    @TypeChecked
    void buildBruhState() {
        testTeam().build('backend', 'main', 1)
        otherTeam()
    }

    def "GetProjectData"() {
        given:
        String VERIFY_URL = "${baseUrl()}/projects"
        when:
        ResponseEntity<List> responseEntity = restTemplate.getForEntity(VERIFY_URL, List)

        then:
        responseEntity.getStatusCode() == HttpStatus.OK

        and:
        responseEntity.getBody().size() > 0
    }

    def "Toggle Project active"() {
        given:
        Long projectId = projectId('test-team', 'backend')
        String ACTIVATE_URL = "${baseUrl()}/projects/active/${projectId}"
        String DE_ACTIVATE_URL = "${baseUrl()}/projects/inactive/${projectId}"
        String WRONG_ID_URL = "${baseUrl()}/projects/inactive/-1"
        when:
        ResponseEntity<IProject> deActivation = restTemplate.postForEntity(DE_ACTIVATE_URL, null, IProject)
        ResponseEntity<IProject> activation = restTemplate.postForEntity(ACTIVATE_URL, null, IProject)
        ResponseEntity<IProject> notFoundCall = restTemplate.postForEntity(WRONG_ID_URL, null, IProject)

        then:
        activation.getStatusCode() == HttpStatus.OK
        deActivation.getStatusCode() == HttpStatus.OK

        and:
        activation.getBody().active == true
        deActivation.getBody().active == false

        and:
        notFoundCall.getStatusCode() == HttpStatus.NOT_FOUND
    }

    def "Toggle Branch active"() {
        given:
        Long branchId = branchId('test-team', 'backend', 'main')
        String ACTIVATE_URL = "${baseUrl()}/projects/branch-active/${branchId}"
        String DE_ACTIVATE_URL = "${baseUrl()}/projects/branch-inactive/${branchId}"
        String WRONG_ID_URL = "${baseUrl()}/projects/branch-inactive/-1"
        when:
        ResponseEntity<IBranch> deActivation = restTemplate.postForEntity(DE_ACTIVATE_URL, null, IBranch)
        ResponseEntity<IBranch> activation = restTemplate.postForEntity(ACTIVATE_URL, null, IBranch)
        ResponseEntity<IProject> notFoundCall = restTemplate.postForEntity(WRONG_ID_URL, null, IProject)

        then:
        activation.getStatusCode() == HttpStatus.OK
        deActivation.getStatusCode() == HttpStatus.OK

        and:
        activation.getBody().active == true
        deActivation.getBody().active == false

        and:
        notFoundCall.getStatusCode() == HttpStatus.NOT_FOUND
    }
}
