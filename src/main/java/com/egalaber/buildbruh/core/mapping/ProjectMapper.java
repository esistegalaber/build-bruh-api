package com.egalaber.buildbruh.core.mapping;

import com.egalaber.buildbruh.api.model.IProject;
import com.egalaber.buildbruh.core.domain.Project;

public class ProjectMapper {
    private ProjectMapper() {
    }

    public static IProject toApi(Project project) {
        return new IProject(
                project.getId(),
                project.getName(),
                project.getActive(),
                project.getBranches().stream().map(BranchMapper::toApi).toList()
        );
    }
}
