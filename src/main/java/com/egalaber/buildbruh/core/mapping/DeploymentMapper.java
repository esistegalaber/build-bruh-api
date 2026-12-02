package com.egalaber.buildbruh.core.mapping;

import com.egalaber.buildbruh.api.model.IDeployment;
import com.egalaber.buildbruh.core.domain.Deployment;

public class DeploymentMapper {
    private DeploymentMapper() {}

    public static IDeployment toApi(Deployment deployment) {
        return new IDeployment(
                deployment.getId(),
                deployment.getServer().getName(),
                deployment.getDeployedAt(),
                deployment.getBuilds().stream().map(BuildMapper::toApi).toList(),
                deployment.getLabels().stream()
                        .map(DeploymentLabelMapper::toApi)
                        .toList());
    }
}
