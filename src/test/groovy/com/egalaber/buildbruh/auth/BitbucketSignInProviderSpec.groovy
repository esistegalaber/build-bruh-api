package com.egalaber.buildbruh.auth

import static com.egalaber.buildbruh.auth.MockBitbucket.ACME_UUID
import static com.egalaber.buildbruh.auth.MockBitbucket.JO_UUID
import static com.egalaber.buildbruh.auth.MockBitbucket.USER_UUID
import static com.egalaber.buildbruh.auth.MockBitbucket.workspace

import spock.lang.Specification

/** The pieces of the Bitbucket sign-in that the REST specs don't reach, against the mock Bitbucket. */
class BitbucketSignInProviderSpec extends Specification {

    BitbucketSignInProvider provider = new BitbucketSignInProvider(MockBitbucket.url('/2.0/user/workspaces'))

    def setup() {
        MockBitbucket.reset()
    }

    private SignInProvider.Profile profile(String nickname = 'jo-nick') {
        new SignInProvider.Profile(USER_UUID, nickname, 'Jo Doe', 'https://bitbucket.example/a.png')
    }

    def "The user is read from the uuid, the nickname, the display name and the nested avatar link"() {
        expect:
        provider.profile([uuid: USER_UUID, nickname: 'jo-nick', display_name: 'Jo Doe',
                          links: [avatar: [href: 'https://bitbucket.example/a.png']]]) ==
                new SignInProvider.Profile(USER_UUID, 'jo-nick', 'Jo Doe', 'https://bitbucket.example/a.png')
    }

    def "A user without a uuid or a nickname can't be told, and a missing avatar or display name reads as none"() {
        expect:
        provider.profile(attributes) == expected

        where:
        attributes                                  | expected
        [nickname: 'jo']                            | null
        [uuid: 7, nickname: 'jo']                   | null
        [uuid: '{1}']                               | null
        [uuid: '{1}', nickname: 'jo', links: 'x']   | new SignInProvider.Profile('{1}', 'jo', null, null)
        [uuid: '{1}', nickname: 'jo', display_name: 5,
         links: [avatar: [name: 'none']]]           | new SignInProvider.Profile('{1}', 'jo', null, null)
    }

    def "The Solo-Team takes the user's uuid and avatar, the personal workspace's slug as login, and is not listed twice"() {
        when:
        SignInProvider.Reading reading = provider.read(profile(), [:], MockBitbucket.ACCESS_TOKEN)

        then:
        reading.soloTeam() == [login: 'jo', avatarUrl: 'https://bitbucket.example/a.png', id: USER_UUID]
        reading.organisations().read()
        reading.organisations().entries()*.login == ['acme', 'Beta']
        reading.organisations().entries()*.id.first() == ACME_UUID
        MockBitbucket.workspaceRequests().size() == 1
        MockBitbucket.workspaceRequests().first().queryParams.get('pagelen').firstValue() == '30'
    }

    def "Without a personal workspace the nickname is the login, and a workspace of that slug ignoring case is left out"() {
        given:
        MockBitbucket.workspacesAre([workspace('JO-Nick', JO_UUID, false, null), workspace('acme', ACME_UUID, false, null)])

        when:
        SignInProvider.Reading reading = provider.read(profile(), [:], MockBitbucket.ACCESS_TOKEN)

        then:
        reading.soloTeam().login == 'jo-nick'
        reading.organisations().entries()*.login == ['acme']
    }

    def "A workspace without a slug or a uuid is left out"() {
        given:
        MockBitbucket.SERVER.stubFor(com.github.tomakehurst.wiremock.client.WireMock
                .get(com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo('/2.0/user/workspaces'))
                .willReturn(com.github.tomakehurst.wiremock.client.WireMock.aResponse()
                        .withHeader('Content-Type', 'application/json')
                        .withBody(groovy.json.JsonOutput.toJson([values: [
                                workspace('acme', ACME_UUID, false, null),
                                [workspace: [uuid: '{x}']],
                                [workspace: [slug: 'no-uuid']],
                                'not an object',
                                [administrator: true]]]))))

        when:
        SignInProvider.Reading reading = provider.read(profile(), [:], MockBitbucket.ACCESS_TOKEN)

        then:
        reading.organisations().entries()*.login == ['acme']
    }

    def "An answer without values reads as no workspaces, but read"() {
        given:
        MockBitbucket.SERVER.stubFor(com.github.tomakehurst.wiremock.client.WireMock
                .get(com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo('/2.0/user/workspaces'))
                .willReturn(com.github.tomakehurst.wiremock.client.WireMock.aResponse()
                        .withHeader('Content-Type', 'application/json').withBody('{}')))

        when:
        SignInProvider.Reading reading = provider.read(profile(), [:], MockBitbucket.ACCESS_TOKEN)

        then:
        reading.soloTeam().login == 'jo-nick'
        reading.organisations().read()
        reading.organisations().entries().isEmpty()
    }

    def "A failed workspaces call lists the Solo-Team named by the nickname, not read"() {
        given:
        MockBitbucket.workspacesFailWith(500)

        when:
        SignInProvider.Reading reading = provider.read(profile(), [:], MockBitbucket.ACCESS_TOKEN)

        then:
        reading.soloTeam().login == 'jo-nick'
        !reading.organisations().read()
        reading.organisations().entries().isEmpty()
    }

    def "A workspaces address nobody answers reads as not read too"() {
        when:
        SignInProvider.Reading reading = new BitbucketSignInProvider('http://localhost:1/2.0/user/workspaces')
                .read(profile(), [:], 'x')

        then:
        !reading.organisations().read()
        reading.soloTeam().login == 'jo-nick'
    }

    def "The id of a signed-in user is the uuid for Bitbucket and the decimal id for the others"() {
        expect:
        SignInProvider.userId('bitbucket', [uuid: USER_UUID, id: 5]) == USER_UUID
        SignInProvider.userId('bitbucket', [id: 5]) == null
        SignInProvider.userId('github', [id: 5_000_000_000L]) == '5000000000'
        SignInProvider.userId('gitlab', [id: 'x']) == null
    }
}
