package com.egalaber.buildbruh.core.repository;

import com.egalaber.buildbruh.core.domain.BuildSetTemplate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface BuildSetTemplateRepository
        extends CrudRepository<BuildSetTemplate, Long>,
                PagingAndSortingRepository<BuildSetTemplate, Long>,
                JpaSpecificationExecutor<BuildSetTemplate> {
    @Query("SELECT bs.name FROM BuildSetTemplate bs ORDER BY bs.id")
    List<String> allNames();
}
