package com.egalaber.buildbruh.auth.repository;

import com.egalaber.buildbruh.auth.domain.Team;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;

public interface TeamRepository extends CrudRepository<Team, Long>, JpaSpecificationExecutor<Team> {}
