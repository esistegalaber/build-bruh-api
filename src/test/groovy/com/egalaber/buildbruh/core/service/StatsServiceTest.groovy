package com.egalaber.buildbruh.core.service


import com.egalaber.buildbruh.BaseBuildBruhSpec
import com.egalaber.buildbruh.api.model.IBuildBruhStats
import org.springframework.beans.factory.annotation.Autowired
import spock.lang.Subject

/**
 * Created by Josip.Mihelko @ Gmail
 */
class StatsServiceTest extends BaseBuildBruhSpec {

    @Subject
    @Autowired
    StatsService statesService

    @Override
    Closure dbState() {
        return credentials({
            build('backend', 'main', 1)
        })
    }

    def "Stats"() {
        when:
        IBuildBruhStats stats = statesService.stats()

        then:
        stats.numberOfBuilds > 0
    }
}
