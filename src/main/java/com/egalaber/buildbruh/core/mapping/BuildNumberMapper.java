package com.egalaber.buildbruh.core.mapping;

import com.egalaber.buildbruh.api.model.IBuildNumber;
import com.egalaber.buildbruh.core.domain.BuildNumber;

public class BuildNumberMapper {
    private BuildNumberMapper() {
    }

    public static IBuildNumber toApi(BuildNumber buildNumber) {
        return new IBuildNumber(buildNumber.getProject(), buildNumber.getBranch(), buildNumber.getNumber());
    }
}
