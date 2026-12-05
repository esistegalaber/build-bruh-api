package com.egalaber.buildbruh.core.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.TenantId;

/**
 * The Team an entity belongs to. Hibernate sets it on insert and adds it to every query, from the tenant that
 * {@link com.egalaber.buildbruh.auth.TeamTenantResolver} names, so services and specifications don't mention it.
 */
@MappedSuperclass
@Getter
@Setter
public abstract class TeamOwned {

    @TenantId
    @Column(name = "team_id", nullable = false, updatable = false)
    private Long teamId;
}
