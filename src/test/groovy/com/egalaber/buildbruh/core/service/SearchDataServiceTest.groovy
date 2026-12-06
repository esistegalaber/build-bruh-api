package com.egalaber.buildbruh.core.service

import com.egalaber.buildbruh.BaseBuildBruhSpec
import com.egalaber.buildbruh.api.model.ISearchData
import org.springframework.beans.factory.annotation.Autowired
import spock.lang.Subject

class SearchDataServiceTest extends BaseBuildBruhSpec {
    @Subject
    @Autowired
    SearchDataService service

    @Override
    Closure dbState() {
        return credentials({
            build('backend', 'main', 1)
        })
    }

    def "SearchData"() {
        when:
        ISearchData searchData = service.searchData()

        then:
        !searchData.projectNames.isEmpty()
        and:
        !searchData.projectBranches.isEmpty()
    }

}
