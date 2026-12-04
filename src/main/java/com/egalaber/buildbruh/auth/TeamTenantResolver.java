package com.egalaber.buildbruh.auth;

import java.util.Optional;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * The tenant of Hibernate's sessions is the Team of the request: the one of the {@link TeamAuthentication} in Spring
 * Security's context. Core entities carry it as {@code team_id} ({@link com.egalaber.buildbruh.core.domain.TeamOwned}).
 * Without a TeamAuthentication there is no tenant, and no root tenant: it throws instead of seeing nothing or
 * everything.
 */
@Component
public class TeamTenantResolver implements CurrentTenantIdentifierResolver<Long> {

    @Override
    public Long resolveCurrentTenantIdentifier() {
        return currentTeamId()
                .orElseThrow(() -> new IllegalStateException(
                        "The code does not act for a Team: there is no TeamAuthentication in the context"));
    }

    /** The id of the Team of the {@link TeamAuthentication} in the context; empty without one. */
    public Optional<Long> currentTeamId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof TeamAuthentication team) {
            return Optional.of(team.getTeamId());
        }
        return Optional.empty();
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return true;
    }
}
