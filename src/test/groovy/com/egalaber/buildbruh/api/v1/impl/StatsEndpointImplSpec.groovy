package com.egalaber.buildbruh.api.v1.impl

import com.egalaber.buildbruh.api.BaseRestSpec
import com.egalaber.buildbruh.api.model.IBuildBruhStats
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

class StatsEndpointImplSpec extends BaseRestSpec {

    @Override
    Closure dbState() {
        return credentials({
            build('backend', 'main', 1)
        })
    }

    def "Stats"() {
        given:
        String STATS_URL = "${baseUrl()}/stats"

        when:
        ResponseEntity<IBuildBruhStats> responseEntity = restTemplate.getForEntity(STATS_URL, IBuildBruhStats)

        then:
        responseEntity.statusCode == HttpStatus.OK
    }
}
