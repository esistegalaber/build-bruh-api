package com.egalaber.buildbruh.core.repository;

import com.egalaber.buildbruh.core.domain.BuildLabel;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

public interface BuildLabelRepository
        extends CrudRepository<BuildLabel, Long>,
                PagingAndSortingRepository<BuildLabel, Long>,
                JpaSpecificationExecutor<BuildLabel> {
    @Query("SELECT DISTINCT l.key FROM BuildLabel l ORDER BY l.key")
    Set<String> distinctLabelKeys();

    /** Usage of every key/value pair whose key is one of {@code lowerCaseKeys}. */
    @Query("SELECT new com.egalaber.buildbruh.core.repository.LabelUsage(l.key, l.value, COUNT(DISTINCT l.build.id)) "
            + "FROM BuildLabel l WHERE LOWER(l.key) IN :lowerCaseKeys GROUP BY l.key, l.value")
    List<LabelUsage> usagesOf(@Param("lowerCaseKeys") Collection<String> lowerCaseKeys);

    /** Usage of every key that is one of {@code lowerCaseKeys}, whatever the value. */
    @Query("SELECT new com.egalaber.buildbruh.core.repository.LabelKeyUsage(l.key, COUNT(DISTINCT l.build.id)) "
            + "FROM BuildLabel l WHERE LOWER(l.key) IN :lowerCaseKeys GROUP BY l.key")
    List<LabelKeyUsage> keyUsagesOf(@Param("lowerCaseKeys") Collection<String> lowerCaseKeys);
}
