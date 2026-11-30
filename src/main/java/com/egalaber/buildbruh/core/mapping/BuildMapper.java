package com.egalaber.buildbruh.core.mapping;

import com.egalaber.buildbruh.api.model.IBuild;
import com.egalaber.buildbruh.core.domain.Build;

public class BuildMapper {
    private BuildMapper() {
    }

    public static IBuild toApi(Build build) {
        return new IBuild(
                build.getId(),
                build.getProject(),
                build.getBranch(),
                build.getBuildNumber(),
                build.getLabels().stream().map(BuildLabelMapper::forApi).toList()
        );
    }
}
