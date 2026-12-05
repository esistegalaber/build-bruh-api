package com.egalaber.buildbruh.api.model


import nl.jqno.equalsverifier.EqualsVerifier
import nl.jqno.equalsverifier.Warning
import spock.lang.Specification

class EqualsAndHashCodeOfApiModelsTest extends Specification {

    def "Equals and hashCode of IBuild"() {
        expect:
        EqualsVerifier.simple().forClass(IBuild)
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of IBuildNumber"() {
        expect:
        EqualsVerifier.simple().forClass(IBuildNumber)
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of IBuildBruhStats"() {
        expect:
        EqualsVerifier.simple().forClass(IBuildBruhStats)
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of IProject"() {
        expect:
        EqualsVerifier.simple().forClass(IProject)
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of IBranch"() {
        expect:
        EqualsVerifier.simple().forClass(IBranch)
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of IServer"() {
        expect:
        EqualsVerifier.simple().forClass(IServer)
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of IDeployment"() {
        expect:
        EqualsVerifier.simple().forClass(IDeployment)
                .usingGetClass()
                .verify()
    }
}
