package com.egalaber.buildbruh.core.service

import com.egalaber.buildbruh.BaseBuildBruhSpec
import com.egalaber.buildbruh.api.model.IProject
import groovy.transform.TypeChecked
import org.springframework.beans.factory.annotation.Autowired
import spock.lang.Subject

class ProjectServiceTest extends BaseBuildBruhSpec {
    @Subject
    @Autowired
    ProjectService projectService

    @Override
    @TypeChecked
    void buildBruhState() {
        testTeam().build('backend', 'main', 1).project('abandoned', active: false)
        otherTeam()
    }

    def "ProjectData with only active projects"() {
        when: 'get project data'
        List<IProject> data = projectService.projectData(false)

        then: 'data list of projects returned'
        !data.isEmpty()

        and: 'but only active ones'
        data.every { project ->
            project.active
        }
    }

    def "ProjectData with including inactive projects"() {
        when: 'get project data'
        List<IProject> data = projectService.projectData(true)

        then: 'data list of projects returned'
        !data.isEmpty()

        and: 'including the inactive one'
        data.find { project ->
            project.active == false
        } != null
    }
}
