package com.egalaber.buildbruh.core.repository;

import com.egalaber.buildbruh.core.domain.Server;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface ServerRepository
        extends CrudRepository<Server, Long>,
                PagingAndSortingRepository<Server, Long>,
                JpaSpecificationExecutor<Server> {}
