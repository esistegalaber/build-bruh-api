package com.egalaber.buildbruh.api

import static com.egalaber.buildbruh.api.model.ApiModels.aBuildSearch
import static com.egalaber.buildbruh.api.model.ApiModels.aBuildSetTemplate
import static com.egalaber.buildbruh.api.model.ApiModels.aBuildTemplate
import static com.egalaber.buildbruh.api.model.ApiModels.aDeployment

import com.egalaber.buildbruh.api.model.IBuild
import com.egalaber.buildbruh.api.model.IBuildSearchResult
import com.egalaber.buildbruh.api.model.IBuildSetTemplate
import com.egalaber.buildbruh.api.model.IDeployment
import com.egalaber.buildbruh.api.model.IExceptionInfo
import com.egalaber.buildbruh.api.model.ILabelDefinition
import com.egalaber.buildbruh.api.model.ILabelDefinitionChange
import com.egalaber.buildbruh.api.model.ILabelSettings
import com.egalaber.buildbruh.api.model.IProject
import com.egalaber.buildbruh.api.model.ISearchData
import com.egalaber.buildbruh.api.model.IServer
import com.egalaber.buildbruh.api.model.LabelType
import com.egalaber.buildbruh.api.model.LabelValidation
import org.springframework.boot.resttestclient.TestRestTemplate
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpEntity
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

/**
 * Whom a row belongs to when /api/v1 creates it, and what may exist once per Team instead of once overall.
 */
class TeamOwnedWritesSpec extends BaseTeamScopedSpec {

    // TC2
    def "A build other-team registers, and the project and branch created for it, belong to other-team; test-team sees none of them"() {
        when:
        IBuild created = registerBuild(other, 'newproj', 'main', 1)
        awaitTracked('newproj', 'main')

        then: 'the build, the project and the branch are other-team\'s'
        jdbc.queryForObject('select team_id from build where id = ?', Long, created.id) == OTHER_TEAM_ID
        jdbc.queryForList('select team_id from project where name = ?', Long, 'newproj') == [OTHER_TEAM_ID]
        jdbc.queryForList('''
                select b.team_id from branch b join project p on p.id = b.project_id
                where p.name = ? and b.name = ?''', Long, 'newproj', 'main') == [OTHER_TEAM_ID]

        and: 'other-team sees them'
        other.getForEntity("${baseUrl()}/builds/${created.id}", IBuild).statusCode == HttpStatus.OK
        other.getForEntity("${baseUrl()}/projects", IProject[]).body*.name.contains('newproj')
        other.getForEntity("${baseUrl()}/search-data", ISearchData).body.projectNames.contains('newproj')

        and: 'test-team sees none of them: not in builds, projects or search data'
        restTemplate.getForEntity("${baseUrl()}/builds/${created.id}", IBuild).statusCode == HttpStatus.NOT_FOUND
        restTemplate.postForEntity("${baseUrl()}/builds/search", aBuildSearch(project: 'newproj'), IBuildSearchResult).body.totalElements == 0
        !restTemplate.getForEntity("${baseUrl()}/projects", IProject[]).body*.name.contains('newproj')
        !restTemplate.getForEntity("${baseUrl()}/search-data", ISearchData).body.projectNames.contains('newproj')
    }

    // TC3
    def "Both Teams can create the server prod"() {
        when:
        ResponseEntity<IDeployment> mineDeployed = restTemplate.postForEntity("${baseUrl()}/deployments",
                aDeployment(serverName: 'prod', builds: []), IDeployment)
        ResponseEntity<IDeployment> othersDeployed = other.postForEntity("${baseUrl()}/deployments",
                aDeployment(serverName: 'prod', builds: []), IDeployment)
        IServer mine = restTemplate.getForEntity("${baseUrl()}/servers", IServer[]).body.find { it.name == 'prod' }
        IServer others = other.getForEntity("${baseUrl()}/servers", IServer[]).body.find { it.name == 'prod' }

        then:
        mineDeployed.statusCode == HttpStatus.OK
        othersDeployed.statusCode == HttpStatus.OK

        and: 'each has its own prod, and the servers of the other Team stay out'
        mine
        others
        mine.id != others.id
        restTemplate.getForEntity("${baseUrl()}/servers", IServer[]).body*.name.sort() == ['prod', 'prod-1', 'staging', 'testserver']
        other.getForEntity("${baseUrl()}/servers", IServer[]).body*.name.sort() == ['other-server', 'prod']
    }

    // TC3
    def "Both Teams can create the build set staging"() {
        given:
        IBuildSetTemplate staging = aBuildSetTemplate(name: 'staging',
                buildTemplates: [aBuildTemplate(project: 'backend', branch: 'main')])

        when:
        ResponseEntity<IBuildSetTemplate> mine = restTemplate.postForEntity("${baseUrl()}/build-sets", staging, IBuildSetTemplate)
        ResponseEntity<IBuildSetTemplate> others = other.postForEntity("${baseUrl()}/build-sets", staging, IBuildSetTemplate)

        then:
        mine.statusCode == HttpStatus.OK
        others.statusCode == HttpStatus.OK
        mine.body.id != others.body.id

        and: 'each reads its own'
        restTemplate.getForEntity("${baseUrl()}/build-sets/staging", IBuildSetTemplate).body.id == mine.body.id
        other.getForEntity("${baseUrl()}/build-sets/staging", IBuildSetTemplate).body.id == others.body.id
        other.getForEntity("${baseUrl()}/build-sets/names", List).body == ['staging']
    }

    // TC3
    def "Both Teams can create the label definition env, each with its own type"() {
        when:
        ResponseEntity<ILabelDefinitionChange> mine = put(restTemplate, "${baseUrl()}/label-definitions/env", [type: 'BOOLEAN'])
        ResponseEntity<ILabelDefinitionChange> others = put(other, "${baseUrl()}/label-definitions/env",
                [type: 'ENUM', allowedValues: ['dev', 'prod']])

        then:
        mine.statusCode == HttpStatus.OK
        others.statusCode == HttpStatus.OK

        and: 'the second did not replace the first'
        restTemplate.getForEntity("${baseUrl()}/label-definitions/env", ILabelDefinition).body.type == LabelType.BOOLEAN
        other.getForEntity("${baseUrl()}/label-definitions/env", ILabelDefinition).body.type == LabelType.ENUM
        other.getForEntity("${baseUrl()}/label-definitions", ILabelDefinition[]).body*.key.sort() == ['env', 'other-label']
    }

    // TC3
    def "Both Teams can set their label settings, each its own"() {
        given:
        String url = "${baseUrl()}/label-settings"

        when:
        ResponseEntity<ILabelSettings> mine = restTemplate.exchange(url, HttpMethod.PUT,
                new HttpEntity<>([labelValidation: 'STRICT']), ILabelSettings)
        ResponseEntity<ILabelSettings> others = other.exchange(url, HttpMethod.PUT,
                new HttpEntity<>([labelValidation: 'OFF']), ILabelSettings)

        then:
        mine.statusCode == HttpStatus.OK
        others.statusCode == HttpStatus.OK

        and: 'the second did not change the first'
        restTemplate.getForEntity(url, ILabelSettings).body.labelValidation == LabelValidation.STRICT
        other.getForEntity(url, ILabelSettings).body.labelValidation == LabelValidation.OFF
    }

    // TC3 (guard)
    def "A build set name that exists in the Team is refused with 400"() {
        given:
        IBuildSetTemplate staging = aBuildSetTemplate(name: 'staging',
                buildTemplates: [aBuildTemplate(project: 'backend', branch: 'main')])
        restTemplate.postForEntity("${baseUrl()}/build-sets", staging, IBuildSetTemplate)

        when:
        ResponseEntity<IExceptionInfo> duplicate = restTemplate.postForEntity("${baseUrl()}/build-sets", staging, IExceptionInfo)

        then:
        duplicate.statusCode == HttpStatus.BAD_REQUEST
        duplicate.body.key == IExceptionInfo.KeyEnum.INVALID_REQUEST
    }

    // TC3 (guard)
    def "A second #what with the name of one the Team has is refused by the database"() {
        given: 'test-team has the first one'
        jdbc.update(firstInsert, TEST_TEAM_ID)

        when:
        jdbc.update(firstInsert, TEST_TEAM_ID)

        then:
        thrown(DataIntegrityViolationException)

        where:
        what                   | firstInsert
        'server'               | "insert into server (name, team_id) values ('dup-server', ?)"
        'label definition key' | "insert into label_definition (label_key, team_id) values ('dup-key', ?)"
        'setting key'          | "insert into setting (setting_key, setting_value, team_id) values ('dup.key', 'v', ?)"
    }

    private static ResponseEntity<ILabelDefinitionChange> put(TestRestTemplate client, String url, Map body) {
        client.exchange(url, HttpMethod.PUT, new HttpEntity<>(body), ILabelDefinitionChange)
    }
}
