package com.egalaber.buildbruh.api

import static com.egalaber.buildbruh.api.model.ApiModels.aBuild

import com.egalaber.buildbruh.BaseBuildBruhSpec
import com.egalaber.buildbruh.api.model.IBuild
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.jdbc.core.JdbcTemplate

/** A REST spec that declares no state of its own gets the credentials of both Teams, and no data. */
class DefaultCredentialsSpec extends BaseRestSpec {

    @Autowired
    JdbcTemplate jdbc

    // TC3
    def "With the default state the test token and the other Team's token each work as their Team, and no data exists"() {
        expect: 'test-team is the first Team, with the id the specs rely on'
        teamId('test-team') == BaseBuildBruhSpec.TEST_TEAM_ID

        when:
        ResponseEntity<IBuild> mine = restTemplate.postForEntity("${baseUrl()}/builds/create",
                aBuild(project: 'credentials-mine', branch: 'main', buildNumber: 1), IBuild)
        ResponseEntity<IBuild> theirs = otherTeamClient().postForEntity("${baseUrl()}/builds/create",
                aBuild(project: 'credentials-theirs', branch: 'main', buildNumber: 1), IBuild)

        then:
        mine.statusCode == HttpStatus.OK
        theirs.statusCode == HttpStatus.OK

        and: 'each build belongs to the Team of its token'
        jdbc.queryForObject('select team_id from build where project = \'credentials-mine\'', Long) == teamId('test-team')
        jdbc.queryForObject('select team_id from build where project = \'credentials-theirs\'', Long) == teamId('other-team')

        and: 'the default state holds the credentials only: these two builds are all the data there is'
        jdbc.queryForObject('select count(*) from build', Long) == 2L
    }
}
