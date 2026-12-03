package com.egalaber.buildbruh.core.repository;

import com.egalaber.buildbruh.core.domain.Branch;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface BranchRepository
        extends CrudRepository<Branch, Long>,
                PagingAndSortingRepository<Branch, Long>,
                JpaSpecificationExecutor<Branch> {}
