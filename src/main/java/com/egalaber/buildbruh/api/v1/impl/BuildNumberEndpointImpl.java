package com.egalaber.buildbruh.api.v1.impl;

import com.egalaber.buildbruh.api.model.IBranchedProject;
import com.egalaber.buildbruh.api.model.IBuildNumber;
import com.egalaber.buildbruh.api.v1.BuildNumbersApi;
import com.egalaber.buildbruh.core.service.BuildNumberService;
import jakarta.transaction.Transactional;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implements {@link BuildNumbersApi}, which is generated from build-bruh-contract ({@code openapi/build-bruh-api.yaml}).
 */
@RestController
@Transactional
public class BuildNumberEndpointImpl implements BuildNumbersApi {
    private final BuildNumberService buildNumberService;

    public BuildNumberEndpointImpl(BuildNumberService buildNumberService) {
        this.buildNumberService = buildNumberService;
    }

    @Override
    public IBuildNumber nextBuildNumber(IBranchedProject branchedProject) {
        return buildNumberService.next(branchedProject.project(), branchedProject.branch());
    }

    @Override
    public IBuildNumber currentBuildNumber(String project, String branch) {
        return buildNumberService.current(project, branch);
    }

    @Override
    public IBuildNumber setBuildNumber(IBuildNumber buildNumber) {
        return buildNumberService.set(buildNumber.project(), buildNumber.branch(), buildNumber.number());
    }
}
