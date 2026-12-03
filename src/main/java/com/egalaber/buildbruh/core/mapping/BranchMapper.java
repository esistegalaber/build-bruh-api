package com.egalaber.buildbruh.core.mapping;

import com.egalaber.buildbruh.api.model.IBranch;
import com.egalaber.buildbruh.core.domain.Branch;

public class BranchMapper {
    private BranchMapper() {}

    public static IBranch toApi(Branch branch) {
        return new IBranch(
                branch.getId(),
                branch.getName(),
                branch.getActive(),
                branch.getProject().getId());
    }
}
