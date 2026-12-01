package com.egalaber.buildbruh.api

import static com.egalaber.buildbruh.api.model.ApiModels.aBuild

import com.egalaber.buildbruh.api.model.IBuild
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.jdbc.core.JdbcTemplate

class TestDataIdsSpec extends BaseRestSpec {

    @Autowired
    JdbcTemplate jdbcTemplate

    // TC5 (the test data inserts explicit ids; the database must still hand out fresh ones afterwards)
    def "A build created without an id gets an id greater than every build id in the test data"() {
        given: 'the test data is loaded'
        Long highestTestDataId = jdbcTemplate.queryForObject('select max(id) from build', Long)

        when:
        ResponseEntity<IBuild> response = restTemplate.postForEntity("${baseUrl()}/builds/create",
                aBuild(project: 'backend', branch: 'main', buildNumber: 99), IBuild)

        then:
        response.statusCode == HttpStatus.OK

        and:
        response.body.id > highestTestDataId
    }
}
