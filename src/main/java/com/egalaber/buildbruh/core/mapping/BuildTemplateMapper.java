package com.egalaber.buildbruh.core.mapping;

import com.egalaber.buildbruh.api.model.IBuildTemplate;
import com.egalaber.buildbruh.core.domain.BuildTemplate;
import java.util.Map;

public class BuildTemplateMapper {
    private BuildTemplateMapper() {}

    public static IBuildTemplate toApi(BuildTemplate template) {
        return new IBuildTemplate(
                template.getId(),
                template.getProject(),
                template.getBranch(),
                template.getBuildNumber(),
                Map.of()); // interim: data is not stored yet
    }

    public static BuildTemplate toDomain(IBuildTemplate template) {
        BuildTemplate toReturn = new BuildTemplate();
        toReturn.setProject(template.project());
        toReturn.setBranch(template.branch());
        toReturn.setBuildNumber(template.buildNumber());
        return toReturn;
    }
}
