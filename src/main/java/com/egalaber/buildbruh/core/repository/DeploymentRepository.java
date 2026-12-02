package com.egalaber.buildbruh.core.repository;

import com.egalaber.buildbruh.core.domain.Deployment;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface DeploymentRepository
        extends CrudRepository<Deployment, Long>,
                PagingAndSortingRepository<Deployment, Long>,
                JpaSpecificationExecutor<Deployment> {}
