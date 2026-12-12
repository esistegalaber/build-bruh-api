package com.egalaber.buildbruh.api.v1.impl

import com.egalaber.buildbruh.api.BaseRestSpec
import com.egalaber.buildbruh.api.model.ISearchData
import groovy.transform.TypeChecked
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

class SearchDataEndpointImplSpec extends BaseRestSpec {

    @Override
    @TypeChecked
    void buildBruhState() {
        testTeam().build('backend', 'main', 1)
        otherTeam()
    }

    def "SearchData()"() {
        given:
        String GET_CURRENT_URL = "${baseUrl()}/search-data"

        when:
        ResponseEntity<ISearchData> response = restTemplate.getForEntity(GET_CURRENT_URL, ISearchData)
        ISearchData searchData = response.getBody()

        then:
        response.statusCode == HttpStatus.OK

        and:
        !searchData.projectNames.isEmpty()
    }
}
