package com.egalaber.buildbruh.auth;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

/**
 * Core code needs a Team: every call of a core repository checks that the context holds a {@link TeamAuthentication}.
 * Without one it throws {@link IllegalStateException}, instead of reading nothing (Hibernate's tenant would be
 * {@link HibernateTenantResolver#NO_TEAM}) or writing a row no Team owns.
 */
@Aspect
@Component
public class TeamGuardAspect {

    private final TeamTenantResolver teams;

    public TeamGuardAspect(TeamTenantResolver teams) {
        this.teams = teams;
    }

    @Before("execution(* com.egalaber.buildbruh.core.repository.*Repository+.*(..))")
    void requireTeam() {
        teams.resolveCurrentTenantIdentifier();
    }
}
