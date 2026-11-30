package com.egalaber.buildbruh.core.mapping;

import com.egalaber.buildbruh.api.model.IBuildLabel;
import com.egalaber.buildbruh.core.domain.BuildLabel;

public class BuildLabelMapper {
    private BuildLabelMapper() {
    }

    public static IBuildLabel forApi(BuildLabel buildLabel) {
        return new IBuildLabel(buildLabel.getId(), buildLabel.getKey(), buildLabel.getValue());
    }
}
