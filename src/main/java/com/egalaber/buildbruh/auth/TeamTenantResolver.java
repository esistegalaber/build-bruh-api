package com.egalaber.buildbruh.auth;

import org.hibernate.context.spi.CurrentTenantIdentifierResolver;

/** STUB (red commit of task team-scoped-data): the implementer writes the resolver, see the task's Decisions. */
public class TeamTenantResolver implements CurrentTenantIdentifierResolver<Long> {

    @Override
    public Long resolveCurrentTenantIdentifier() {
        throw new UnsupportedOperationException("not implemented");
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        throw new UnsupportedOperationException("not implemented");
    }
}
