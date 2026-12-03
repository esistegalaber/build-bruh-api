package com.egalaber.buildbruh.core.mapping;

import com.egalaber.buildbruh.api.model.IBuildSetTemplate;
import com.egalaber.buildbruh.core.domain.BuildSetTemplate;

public class BuildSetTemplateMapper {
    private BuildSetTemplateMapper() {}

    public static IBuildSetTemplate toApi(BuildSetTemplate template) {
        return new IBuildSetTemplate(
                template.getId(),
                template.getName(),
                template.getBuildTemplates().stream()
                        .map(BuildTemplateMapper::toApi)
                        .toList());
    }
}
