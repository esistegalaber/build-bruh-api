package com.egalaber.buildbruh.core.mapping;

import com.egalaber.buildbruh.api.model.IDeploymentLabel;
import com.egalaber.buildbruh.core.domain.DeploymentLabel;

public class DeploymentLabelMapper {
    private DeploymentLabelMapper() {
    }

    public static IDeploymentLabel toApi(DeploymentLabel deploymentLabel) {
        return new IDeploymentLabel(deploymentLabel.getId(), deploymentLabel.getKey(), deploymentLabel.getValue());
    }
}
