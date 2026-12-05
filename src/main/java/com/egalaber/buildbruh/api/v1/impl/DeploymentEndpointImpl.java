package com.egalaber.buildbruh.api.v1.impl;

import com.egalaber.buildbruh.api.model.IDeployment;
import com.egalaber.buildbruh.api.model.IDeploymentSearch;
import com.egalaber.buildbruh.api.model.IDeploymentSearchResult;
import com.egalaber.buildbruh.api.v1.DeploymentsApi;
import com.egalaber.buildbruh.core.service.DeploymentService;
import jakarta.transaction.Transactional;
import java.util.Map;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implements {@link DeploymentsApi}, which is generated from the contract ({@code openapi/build-bruh-api.yaml}).
 */
@RestController
@Transactional
public class DeploymentEndpointImpl implements DeploymentsApi {
    private final DeploymentService deploymentService;

    public DeploymentEndpointImpl(DeploymentService deploymentService) {
        this.deploymentService = deploymentService;
    }

    @Override
    public IDeploymentSearchResult searchDeployments(IDeploymentSearch search) {
        return deploymentService.search(search);
    }

    @Override
    public IDeployment createDeployment(IDeployment deployment) {
        return deploymentService.create(deployment);
    }

    @Override
    public IDeployment currentDeployment(String serverName) {
        return deploymentService.current(serverName);
    }

    @Override
    public IDeployment mergeDataToDeployedBuilds(Long deploymentId, Map<String, Object> data) {
        // interim: the data sent is ignored, the deployment comes back unchanged (404 for an unknown id)
        return deploymentService.byId(deploymentId);
    }
}
