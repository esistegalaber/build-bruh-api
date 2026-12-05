package com.egalaber.buildbruh.core.mapping;

import com.egalaber.buildbruh.api.model.IBuild;
import com.egalaber.buildbruh.core.domain.Build;
import java.util.HashMap;

public class BuildMapper {
    private BuildMapper() {}

    public static IBuild toApi(Build build) {
        return new IBuild(
                build.getId(),
                build.getProject(),
                build.getBranch(),
                build.getBuildNumber(),
                new HashMap<>(build.getData()));
    }
}
