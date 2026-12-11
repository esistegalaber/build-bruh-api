package com.egalaber.buildbruh.api.v1.impl;

import com.egalaber.buildbruh.api.fault.DataNotFoundException;
import com.egalaber.buildbruh.api.model.IBuildSet;
import com.egalaber.buildbruh.api.model.IBuildSetTemplate;
import com.egalaber.buildbruh.api.model.IBuildTemplate;
import com.egalaber.buildbruh.api.v1.BuildSetsApi;
import com.egalaber.buildbruh.core.service.BuildService;
import com.egalaber.buildbruh.core.service.BuildSetTemplateService;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Set;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implements {@link BuildSetsApi}, which is generated from build-bruh-contract ({@code openapi/build-bruh-api.yaml}).
 */
@RestController
@Transactional
public class BuildSetEndpointImpl implements BuildSetsApi {
    private final BuildSetTemplateService buildSetTemplateService;
    private final BuildService buildService;

    public BuildSetEndpointImpl(BuildSetTemplateService buildSetTemplateService, BuildService buildService) {
        this.buildSetTemplateService = buildSetTemplateService;
        this.buildService = buildService;
    }

    @Override
    public List<String> listBuildSetNames() {
        return buildSetTemplateService.allBuildSetTemplateNames();
    }

    @Override
    public List<IBuildSetTemplate> listBuildSets() {
        return buildSetTemplateService.allBuildSetTemplates();
    }

    @Override
    public IBuildSetTemplate saveBuildSet(IBuildSetTemplate template) {
        return buildSetTemplateService.save(template);
    }

    @Override
    public IBuildSetTemplate getBuildSet(String name) {
        return buildSetTemplateService
                .byName(name)
                .orElseThrow(() -> new DataNotFoundException("No Environment found with name='" + name + "'"));
    }

    @Override
    public IBuildSet resolveBuildTemplates(Set<IBuildTemplate> buildTemplates) {
        return buildService.buildsOf(buildTemplates);
    }

    @Override
    public IBuildSet resolveBuildSet(String name) {
        return buildService.buildsOf(name);
    }

    @Override
    public void deleteBuildSet(String name) {
        buildSetTemplateService.delete(name);
    }
}
