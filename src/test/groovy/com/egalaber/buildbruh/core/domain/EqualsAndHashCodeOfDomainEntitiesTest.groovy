package com.egalaber.buildbruh.core.domain

import nl.jqno.equalsverifier.EqualsVerifier
import spock.lang.Specification

class EqualsAndHashCodeOfDomainEntitiesTest extends Specification {

    def "Equals and hashCode of Build"() {
        expect:
        EqualsVerifier.forClass(Build)
                .withIgnoredFields('data')
                .withIgnoredFields('teamId', 'version')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of BuildNumber"() {
        expect:
        EqualsVerifier.forClass(BuildNumber)
                .withIgnoredFields('teamId', 'version')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of Project"() {
        expect:
        EqualsVerifier.forClass(Project)
                .withPrefabValues(Branch, new Branch(name: 'main'), new Branch(name: 'dev'))
                .withIgnoredFields('branches')
                .withIgnoredFields('teamId', 'version')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of Branch"() {
        expect:
        EqualsVerifier.forClass(Branch)
                .withPrefabValues(Project, new Project(name: 'main'), new Project(name: 'dev'))
                .withIgnoredFields('teamId', 'version')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of BuildSetTemplate"() {
        expect:
        EqualsVerifier.forClass(BuildSetTemplate)
                .withIgnoredFields('teamId', 'version')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of BuildTemplate"() {
        expect:
        EqualsVerifier.forClass(BuildTemplate)
                .withIgnoredFields('teamId', 'version')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of Deployment"() {
        expect:
        EqualsVerifier.forClass(Deployment)
                .withPrefabValues(Build, new Build(project: 'first'), new Build(project: 'second'))
                .withIgnoredFields('builds', 'data')
                .withIgnoredFields('teamId', 'version')
                .usingGetClass()
                .verify()
    }

    def "Equals and hashCode of Server"() {
        expect:
        EqualsVerifier.forClass(Server)
                .withIgnoredFields('teamId', 'version')
                .usingGetClass()
                .verify()
    }
}
