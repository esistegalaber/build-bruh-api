package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.auth.api.model.IOrganisation
import com.egalaber.buildbruh.auth.domain.User
import spock.lang.Specification

class UserMapperSpec extends Specification {

    def "The Solo-Team is found by the user's login ignoring case, wherever it is in the list"() {
        given:
        User user = new User(provider: 'github', providerUserId: 5L, login: 'Zoe', name: 'Zoe', avatarUrl: null)

        expect:
        UserMapper.toApi(user, [[login: 'beta', avatarUrl: null], [login: 'zoe', avatarUrl: null], [login: 'Alpha', avatarUrl: null]]).organisations() ==
                [new IOrganisation('zoe', null), new IOrganisation('Alpha', null), new IOrganisation('beta', null)]
    }

    def "Without a login match the first organisation is the Solo-Team"() {
        given:
        User user = new User(provider: 'github', providerUserId: 5L, login: 'zoe', name: 'Zoe', avatarUrl: null)

        expect:
        UserMapper.toApi(user, [[login: 'zeta', avatarUrl: null], [login: 'Alpha', avatarUrl: null]]).organisations() ==
                [new IOrganisation('zeta', null), new IOrganisation('Alpha', null)]
    }

    def "No organisations give an empty list"() {
        given:
        User user = new User(provider: 'github', providerUserId: 5L, login: 'zoe', name: 'Zoe', avatarUrl: null)

        expect:
        UserMapper.toApi(user, []).organisations() == []
    }
}
