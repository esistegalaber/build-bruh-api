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

    def "Equals and hashCode of IBuildLabel"() {
        expect:
        EqualsVerifier.simple().forClass(IBuildLabel)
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

    def "Equals and hashCode of IDeploymentLabel"() {
        expect:
        EqualsVerifier.simple().forClass(IDeploymentLabel)
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of ILabelDefinition"() {
        expect:
        EqualsVerifier.simple().forClass(ILabelDefinition)
                // two values other than the contract default (LabelType.STRING), which the constructor puts in for null
                .withPrefabValues(LabelType, LabelType.ENUM, LabelType.URL)
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of ILabelDefinitionChange"() {
        expect:
        EqualsVerifier.simple().forClass(ILabelDefinitionChange)
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of ILabelViolation"() {
        expect:
        EqualsVerifier.simple().forClass(ILabelViolation)
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of ILabelSettings"() {
        expect:
        EqualsVerifier.simple().forClass(ILabelSettings)
                // the constructor turns null into the default OFF, and LabelValidation has no second non-default value
                .suppress(Warning.NULL_FIELDS)
                .usingGetClass()
                .verify()
    }
}
