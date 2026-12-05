package com.egalaber.buildbruh.core.mapping;

import com.egalaber.buildbruh.api.model.IBuild;
import com.egalaber.buildbruh.core.domain.Build;
import java.util.Map;

public class BuildMapper {
    private BuildMapper() {}

    public static IBuild toApi(Build build) {
        return new IBuild(
                build.getId(),
                build.getProject(),
                build.getBranch(),
                build.getBuildNumber(),
                Map.of()); // interim: data is not stored yet
    }
}
