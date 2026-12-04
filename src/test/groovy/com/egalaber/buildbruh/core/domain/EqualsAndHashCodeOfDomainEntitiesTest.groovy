package com.egalaber.buildbruh.core.domain


import nl.jqno.equalsverifier.EqualsVerifier
import nl.jqno.equalsverifier.Warning
import spock.lang.Specification

class EqualsAndHashCodeOfDomainEntitiesTest extends Specification {

    def "Equals and hashCode of Build"() {
        expect:
        EqualsVerifier.forClass(Build)
                .withPrefabValues(BuildLabel, new BuildLabel(key: 'first'), new BuildLabel(key: 'second'))
                .withIgnoredFields("labels")
                .withIgnoredFields('teamId')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of BuildNumber"() {
        expect:
        EqualsVerifier.forClass(BuildNumber)
                .withIgnoredFields('teamId')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of BuildLabel"() {
        expect:
        EqualsVerifier.forClass(BuildLabel)
                .withPrefabValues(Build, new Build(project: 'first'), new Build(project: 'second'))
                .withIgnoredFields('teamId')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of Project"() {
        expect:
        EqualsVerifier.forClass(Project)
                .withPrefabValues(Branch, new Branch(name: 'main'), new Branch(name: 'dev'))
                .withIgnoredFields('branches')
                .withIgnoredFields('teamId')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of Branch"() {
        expect:
        EqualsVerifier.forClass(Branch)
                .withPrefabValues(Project, new Project(name: 'main'), new Project(name: 'dev'))
                .withIgnoredFields('teamId')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of BuildSetTemplate"() {
        expect:
        EqualsVerifier.forClass(BuildSetTemplate)
                .withIgnoredFields('teamId')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of BuildTemplate"() {
        expect:
        EqualsVerifier.forClass(BuildTemplate)
                .withIgnoredFields('teamId')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of Deployment"() {
        expect:
        EqualsVerifier.forClass(Deployment)
                .withIgnoredFields("labels", "builds")
                .withPrefabValues(Build, new Build(project: 'first'), new Build(project: 'second'))
                .withPrefabValues(DeploymentLabel, new DeploymentLabel(key: 'first'), new DeploymentLabel(key: 'second'))
                .withIgnoredFields('builds', 'labels')
                .withIgnoredFields('teamId')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of DeploymentLabel"() {
        expect:
        EqualsVerifier.forClass(DeploymentLabel)
                .withPrefabValues(Deployment, new Deployment(server: new Server(name: 'first')), new Deployment(server: new Server(name: 'second')))
                .withIgnoredFields('teamId')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of Server"() {
        expect:
        EqualsVerifier.forClass(Server)
                .withIgnoredFields('teamId')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of LabelDefinition"() {
        expect:
        EqualsVerifier.forClass(LabelDefinition)
                .withIgnoredFields('teamId')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of Setting"() {
        expect:
        EqualsVerifier.forClass(Setting)
                .suppress(Warning.SURROGATE_OR_BUSINESS_KEY) // the key is a natural key, so equals uses it
                .withIgnoredFields('teamId')
                .usingGetClass()
                .verify()
    }
}
