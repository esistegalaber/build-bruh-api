package com.egalaber.buildbruh.core.service

import static com.egalaber.buildbruh.api.model.ApiModels.*

import com.egalaber.buildbruh.BaseBuildBruhSpec
import com.egalaber.buildbruh.api.fault.DataNotFoundException
import com.egalaber.buildbruh.api.model.IServer
import com.egalaber.buildbruh.core.domain.Server
import org.springframework.beans.factory.annotation.Autowired
import spock.lang.Subject

class ServerServiceTest extends BaseBuildBruhSpec {
    @Subject
    @Autowired
    ServerService serverService

    @Override
    Closure dbState() {
        return credentials({
            server 'testserver'
            server 'staging'
            server 'prod-1'
        })
    }

    def "all"() {
        expect:
        serverService.all().size() == 3
    }

    def "ByName"() {
        expect:
        serverService.byName("prod-1").get().id == written.server('test-team', 'prod-1').id
    }

    def "ByName not found"() {
        expect:
        serverService.byName("nosuchserver").isEmpty()
    }

    def "FindOrCreate with existing"() {
        when:
        Server existing = serverService.findOrCreate("prod-1")

        then:
        existing.id == written.server('test-team', 'prod-1').id
    }

    def "FindOrCreate with new"() {
        when:
        Server created = serverService.findOrCreate("prod-2")

        then:
        created.id
    }

    def "updateServerDetails"() {
        given:
        String newNick = 'Glorious Test-machine'
        String newDescription = 'My private Server'
        IServer server = aServer(id: written.server('test-team', 'testserver').id, nickName: newNick, description: newDescription)

        when:
        IServer updated = serverService.updateServerDetails(server)

        then:
        updated.nickName == newNick
        updated.description == newDescription
    }

    def "updateServerDetails"() {
        given:
        String newNick = 'Glorious Test-machine'
        String newDescription = 'My private Server'
        IServer server = aServer(id: -1L, nickName: newNick, description: newDescription)

        when:
        serverService.updateServerDetails(server)

        then:
        thrown(DataNotFoundException)
    }
}
