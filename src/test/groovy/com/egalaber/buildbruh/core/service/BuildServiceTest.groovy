package com.egalaber.buildbruh.core.service

import static com.egalaber.buildbruh.api.model.ApiModels.aBuild
import static com.egalaber.buildbruh.api.model.ApiModels.aBuildSearch
import static com.egalaber.buildbruh.api.model.ApiModels.aBuildTemplate

import com.egalaber.buildbruh.BaseBuildBruhSpec
import com.egalaber.buildbruh.api.fault.DataNotFoundException
import com.egalaber.buildbruh.api.fault.InvalidRequestException
import com.egalaber.buildbruh.api.model.IBuild
import com.egalaber.buildbruh.api.model.IBuildSearch
import com.egalaber.buildbruh.api.model.IBuildSet
import com.egalaber.buildbruh.api.model.IBuildTemplate
import com.egalaber.buildbruh.core.domain.Build
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.Page
import spock.lang.Subject
import spock.lang.Unroll

class BuildServiceTest extends BaseBuildBruhSpec {
    @Subject
    @Autowired
    BuildService service

    /** backend: builds 1-10 of main and next; frontend: builds 1-3 of main; the build set main takes backend 9 and frontend 1. */
    @Override
    Closure dbState() {
        return credentials({
            (1..10).each { n ->
                build('backend', 'main', n)
                build('backend', 'next', n)
            }
            (1..3).each { n ->
                build('frontend', 'main', n)
            }
            buildSet('main') {
                template('backend', 'main', 9)
                template('frontend', 'main', 1)
            }
            buildSet('feature-test-stage-1')
        })
    }

    def "ById finds existing Build"() {
        when:
        Optional<IBuild> build = service.byId(written.build('test-team', 'backend', 'main', 1).id)

        then:
        build.isPresent()
    }

    def "ById is empty for missing Build"() {
        when:
        Optional<IBuild> build = service.byId(-1L)

        then:
        !build.isPresent()
    }

    def "Create"() {
        expect:
        service.create(
                aBuild(
                        project: 'backend',
                        branch: 'next',
                        buildNumber: 99
                )).id
    }

    def "Create duplicate Build"() {
        when:
        service.create(
                aBuild(
                        project: 'backend',
                        branch: 'next',
                        buildNumber: 1
                ))
        then:
        thrown(InvalidRequestException)
    }


    @Unroll("#message")
    def "Search"() {
        given:
        IBuildSearch buildSearch = aBuildSearch(
                project: theProject,
                branch: theBranch,
                minBuildNumber: theMinBuildNumber,
                maxBuildNumber: theMaxBuildNumber,
                pageSize: 100,
                page: 0
        )
        when:
        Page<Build> result = service.search(buildSearch)

        then:
        result.totalElements == expected

        and:
        if (theProject) {
            result.getContent().project.every {
                it == theProject
            }
        }

        and:
        if (theBranch) {
            result.getContent().branch.every {
                it == theBranch
            }
        }


        where:
        theProject | theBranch | expected | theMinBuildNumber | theMaxBuildNumber | message
        null       | null      | 23       | null              | null              | "Search(): finds all builds for empty search"
        null       | null      | 3        | 1                 | 3                 | "Search(): finds all builds with build number = 2"
        'backend'  | null      | 20       | null              | null              | "Search(): finds all builds of project 'backend'"
        'backend'  | 'main'    | 10       | null              | null              | "Search(): finds all builds of project 'backend' of branch 'master"
    }

    @Unroll("#message")
    def "Latest()"() {
        IBuildTemplate buildTemplate = aBuildTemplate(
                project: theProject,
                branch: theBranch
        )
        when:
        Optional<IBuild> latest = service.withBuildNumberOrLatest(buildTemplate)

        then:
        if (expectedBuildNumber) {
            latest.isPresent()
            latest.get().buildNumber() == expectedBuildNumber
        } else {
            !latest.isPresent()
        }

        where:
        theProject | theBranch        | expectedBuildNumber | message
        'backend'  | 'main'           | 10L                 | "withBuildNumberOrLatest(): finds latest build of branch master"
        'backend'  | 'deleted-branch' | null                | "withBuildNumberOrLatest(): is empty for missing project/branch combo"
    }

    @Unroll("#message")
    def "buildsOf an BuildSetTemplate"() {
        when:
        IBuildSet builds = service.buildsOf(envName)

        then:
        builds.builds.size() == expectedSize

        where:
        envName                | expectedSize | message
        'main'                 | 2            | "buildsOf(): returns 2 builds for well - defined Environment (main)"
        'feature-test-stage-1' | 0            | "buildsOf(): returns 0 builds for un-defined Environment (feature-test-stage-1)"
    }

    @Unroll("#message")
    def "buildsOf an Set of BuildTemplates"() {
        when:
        IBuildSet builds = service.buildsOf(templates)

        then:
        builds.builds.size() == expectedSize

        where:
        templates                                                                                                                | expectedSize | message
        [aBuildTemplate(project: 'backend', branch: 'main')] as Set                                                          | 1            | "buildsOf(): returns 1 builds for well-defined single BuildTemplate"
        [aBuildTemplate(project: 'backend', branch: 'main'), aBuildTemplate(project: 'frontend', branch: 'main')] as Set | 2            | "buildsOf(): returns 2 builds for 2 well-defined BuildTemplates"
        [aBuildTemplate(project: 'missing', branch: 'main')] as Set                                                          | 0            | "buildsOf(): returns 0 builds for un-defined BuildTemplate"
    }

    def "OfEnvironment with wrong env name"() {
        when:
        service.buildsOf('no-such-env')

        then:
        DataNotFoundException e = thrown()
        e.message == "No Environment found with name='no-such-env'"
    }
}
