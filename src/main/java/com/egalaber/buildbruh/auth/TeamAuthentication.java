package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.domain.Team;
import com.egalaber.buildbruh.auth.domain.User;
import java.util.List;
import java.util.Optional;
import org.springframework.security.authentication.AbstractAuthenticationToken;

/**
 * Who an /api/v1 request acts for: the Team it carries a token of, or the one its session names, as
 * {@link TeamCredentialFilter} resolved it. It holds the Team's id and login, and the user for a session (none for a
 * token). {@link com.egalaber.buildbruh.auth.service.CurrentTeam} reads it.
 */
public class TeamAuthentication extends AbstractAuthenticationToken {

    private final long teamId;
    private final String teamLogin;
    /** Null for a token. */
    private final User user;

    /** A request of a Team's token ({@code user} is null) or of a user's session. */
    public TeamAuthentication(Team team, User user) {
        super(List.of());
        this.teamId = team.getId();
        this.teamLogin = team.getLogin();
        this.user = user;
        setAuthenticated(true);
    }

    public long getTeamId() {
        return teamId;
    }

    public String getTeamLogin() {
        return teamLogin;
    }

    /** The signed-in user of a session request; empty for a token. */
    public Optional<User> getUser() {
        return Optional.ofNullable(user);
    }

    @Override
    public Object getCredentials() {
        return "";
    }

    @Override
    public Object getPrincipal() {
        return teamLogin;
    }
}
