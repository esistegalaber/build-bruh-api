package com.egalaber.buildbruh.api.v1.impl

import static com.egalaber.buildbruh.api.model.ApiModels.*

import com.egalaber.buildbruh.api.BaseRestSpec
import com.egalaber.buildbruh.api.model.IServer
import groovy.transform.TypeChecked
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

class ServerEndpointImplSpec extends BaseRestSpec {

    @Override
    @TypeChecked
    void buildBruhState() {
        testTeam().server('testserver').server('staging')
        otherTeam()
    }
    def "AllServers"() {
        given:
        String ALL_SERVERS_URL = "${baseUrl()}/servers"

        when:
        ResponseEntity<IServer[]> response = restTemplate.getForEntity(ALL_SERVERS_URL, IServer[])

        then:
        response.getStatusCode() == HttpStatus.OK

        and:
        response.getBody().length > 0

    }

    def "UpdateServerDetails"() {
        given:
        String newNick = 'Glorious Test-machine'
        String newDescription = 'My private Server'
        IServer server = aServer(id: serverId('test-team', 'testserver'), nickName: newNick, description: newDescription)
        String UPDATE_SERVERS_URL = "${baseUrl()}/servers"

        when:
        ResponseEntity<IServer> response = restTemplate.postForEntity(UPDATE_SERVERS_URL, server, IServer)

        then:
        response.getStatusCode() == HttpStatus.OK

    }
}
