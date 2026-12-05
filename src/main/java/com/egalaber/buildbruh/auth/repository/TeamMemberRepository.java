package com.egalaber.buildbruh.auth.repository;

import com.egalaber.buildbruh.auth.domain.TeamMember;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;

public interface TeamMemberRepository extends CrudRepository<TeamMember, Long>, JpaSpecificationExecutor<TeamMember> {}
