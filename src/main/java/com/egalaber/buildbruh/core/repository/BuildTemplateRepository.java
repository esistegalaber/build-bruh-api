package com.egalaber.buildbruh.core.repository;

import com.egalaber.buildbruh.core.domain.BuildTemplate;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface BuildTemplateRepository
        extends CrudRepository<BuildTemplate, Long>,
                PagingAndSortingRepository<BuildTemplate, Long>,
                JpaSpecificationExecutor<BuildTemplate> {}
