package com.egalaber.buildbruh.api.v1.impl

import static com.egalaber.buildbruh.api.model.ApiModels.*

import com.egalaber.buildbruh.api.BaseRestSpec
import com.egalaber.buildbruh.api.model.IBuildSet
import com.egalaber.buildbruh.api.model.IBuildSetTemplate
import com.egalaber.buildbruh.api.model.IBuildTemplate
import com.egalaber.buildbruh.api.model.IExceptionInfo
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

class BuildSetEndpointImplSpec extends BaseRestSpec {

    /** The build set main takes backend 9 and frontend 1, both of the branch main. */
    @Override
    Closure dbState() {
        return credentials({
            (1..9).each { n ->
                build('backend', 'main', n)
            }
            build('frontend', 'main', 1)
            buildSet('main') {
                template('backend', 'main', 9)
                template('frontend', 'main', 1)
            }
        })
    }

    def "Create new, update and delete it"() {
        given:
        String newEnvName = 'new-crazy-env'
        String SAVE_URL = "${baseUrl()}/build-sets"
        String DELETE_URL = "${baseUrl()}/build-sets/${newEnvName}"
        IBuildSetTemplate newEnvironment = aBuildSetTemplate(
                name: newEnvName,
                buildTemplates: [
                        aBuildTemplate(
                                project: 'backend',
                                branch: 'main'
                        )
                ]
        )

        when:
        ResponseEntity<IBuildSetTemplate> created = restTemplate.postForEntity(SAVE_URL, newEnvironment, IBuildSetTemplate)
        IBuildSetTemplate toUpdate = aBuildSetTemplate(
                id: created.body.id,
                name: created.body.name,
                buildTemplates: created.body.buildTemplates + aBuildTemplate(
                        project: 'frontend',
                        branch: 'main'
                )
        )
        ResponseEntity<IBuildSetTemplate> updated = restTemplate.postForEntity(SAVE_URL, toUpdate, IBuildSetTemplate)

        restTemplate.delete(DELETE_URL)

        then:
        created.statusCode == HttpStatus.OK
        and:
        updated.statusCode == HttpStatus.OK
        and:
        created.getBody().id() == updated.getBody().id()
    }

    def "Get"() {
        given:
        String envName = 'main'
        String GET_URL = "${baseUrl()}/build-sets/${envName}"

        when:
        ResponseEntity<IBuildSetTemplate> responseEntity = restTemplate.getForEntity(GET_URL, IBuildSetTemplate)

        then:
        responseEntity.statusCode == HttpStatus.OK

        and:
        responseEntity.getBody().id
    }

    def "Get DataNotFound"() {
        given:
        String envName = 'wrongName'
        String GET_URL = "${baseUrl()}/build-sets/${envName}"

        when:
        ResponseEntity<IExceptionInfo> responseEntity = restTemplate.getForEntity(GET_URL, IExceptionInfo)

        then:
        responseEntity.statusCode == HttpStatus.NOT_FOUND

        and:
        responseEntity.getBody().key == IExceptionInfo.KeyEnum.NOT_FOUND
        responseEntity.getBody().key.value == 'not-found'
        responseEntity.getBody().description == 'No such data'
        responseEntity.getBody().message == "No Environment found with name='wrongName'"
    }

    def "List all BuildSet names"() {
        given:
        String LIST_URL = "${baseUrl()}/build-sets/names"

        when:
        ResponseEntity<List> responseEntity = restTemplate.getForEntity(LIST_URL, List)

        then:
        responseEntity.statusCode == HttpStatus.OK

        and:
        !responseEntity.body.isEmpty()
    }

    def "VerifyEnvironment with 1 articfact"() {
        given:
        String VERIFY_URL = "${baseUrl()}/build-sets/verify"
        IBuildTemplate artifact = aBuildTemplate(
                project: 'backend',
                branch: 'main'
        )
        when:
        ResponseEntity<IBuildSet> responseEntity = restTemplate.postForEntity(VERIFY_URL, [artifact], IBuildSet)

        then:
        responseEntity.getStatusCode() == HttpStatus.OK

        and:
        responseEntity.getBody().builds.size() == 1
    }

    def "BuildSet of defined environment"() {
        given:
        String templateName = 'main'
        String VERIFY_URL = "${baseUrl()}/build-sets/of/${templateName}"
        when:
        ResponseEntity<IBuildSet> responseEntity = restTemplate.getForEntity(VERIFY_URL, IBuildSet)

        then:
        responseEntity.getStatusCode() == HttpStatus.OK

        and:
        responseEntity.getBody().builds.size() == 2
    }

    def "all BuildSets"() {
        given:
        String GET_URL = "${baseUrl()}/build-sets"

        when:
        ResponseEntity<List> responseEntity = restTemplate.getForEntity(GET_URL, List)

        then:
        responseEntity.getStatusCode() == HttpStatus.OK

        and:
        responseEntity.getBody().size() > 0
    }

    // TC6 (task data-contract), updated by task filter-builds-by-data: a template's data selects the build now
    def "A build set whose templates have data that no build contains resolves to no builds"() {
        given:
        Map buildSet = [name: 'with-data', buildTemplates: [
                [project: 'backend', branch: 'main', buildNumber: 7, data: [qa: 'passed']],
                [project: 'frontend', branch: 'main', data: [git: [branch: 'main']]]]]

        when:
        ResponseEntity<Map> created = restTemplate.postForEntity("${baseUrl()}/build-sets", buildSet, Map)
        ResponseEntity<Map> resolved = restTemplate.getForEntity("${baseUrl()}/build-sets/of/with-data", Map)

        then:
        created.statusCode == HttpStatus.OK
        resolved.statusCode == HttpStatus.OK

        and: 'no build of the test data has data that contains the template data, also not the pinned one: no project has a build'
        resolved.body.builds == [:]
    }
}
