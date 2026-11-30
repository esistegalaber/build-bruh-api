package com.egalaber.buildbruh.core.repository;

import com.egalaber.buildbruh.core.domain.Branch;
import com.egalaber.buildbruh.core.domain.Branch_;
import com.egalaber.buildbruh.core.domain.Project;
import org.springframework.data.jpa.domain.Specification;

public class BranchSpecs {
    private BranchSpecs() {
    }

    public static Specification<Branch> branchOfProjectNamed(Project project, String branchName) {
        return ((root, query, criteriaBuilder) ->
                criteriaBuilder.and(
                        criteriaBuilder.equal(root.get(Branch_.PROJECT), project),
                        criteriaBuilder.equal(root.get(Branch_.NAME), branchName)
                )
        );
    }

    public static Specification<Branch> allBranchesOf(Project project, boolean includingInactive) {
        return ((root, query, criteriaBuilder) ->
                includingInactive ? criteriaBuilder.equal(root.get(Branch_.PROJECT), project) :
                        criteriaBuilder.and(
                                criteriaBuilder.equal(root.get(Branch_.PROJECT), project),
                                criteriaBuilder.equal(root.get(Branch_.ACTIVE), true)
                        )
        );
    }
}
