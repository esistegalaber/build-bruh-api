package com.egalaber.buildbruh.auth;

import org.hibernate.context.spi.CurrentTenantIdentifierResolver;

/**
 * What Hibernate asks for the tenant: {@link TeamTenantResolver}'s, or {@link #NO_TEAM} without a Team.
 * <p>
 * Hibernate needs a tenant for every session it opens, also where no Team acts: at startup, for the auth tables (the
 * credential filter, sign-in, tokens) and when a test transaction begins. No Team has the id {@code NO_TEAM}, so a
 * write under it fails on the foreign key to {@code team}; {@link TeamGuardAspect} makes core code fail on it instead
 * of seeing nothing.
 */
public class HibernateTenantResolver implements CurrentTenantIdentifierResolver<Long> {

    /** The tenant of a session that acts for no Team. No Team has it. */
    public static final long NO_TEAM = 0L;

    private final TeamTenantResolver teams;

    public HibernateTenantResolver(TeamTenantResolver teams) {
        this.teams = teams;
    }

    @Override
    public Long resolveCurrentTenantIdentifier() {
        return teams.currentTeamId().orElse(NO_TEAM);
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return teams.validateExistingCurrentSessions();
    }
}
