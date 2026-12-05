package com.egalaber.buildbruh.auth.service;

import com.egalaber.buildbruh.auth.TeamAuthentication;
import com.egalaber.buildbruh.auth.domain.Team;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * The Team the current /api/v1 request acts for: the Team of its token, or the one its session names. The
 * {@link com.egalaber.buildbruh.auth.TeamCredentialFilter} puts it in Spring Security's context, so it is known only
 * on the thread of such a request.
 */
@Component
public class CurrentTeam {

    private final TeamService teams;

    public CurrentTeam(TeamService teams) {
        this.teams = teams;
    }

    /** The Team of this request; an {@link IllegalStateException} outside a request that passed the filter. */
    public Team get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof TeamAuthentication team)) {
            throw new IllegalStateException("The request does not act for a Team: it is not an /api/v1 request");
        }
        return teams.byId(team.getTeamId())
                .orElseThrow(() -> new IllegalStateException("The Team " + team.getTeamLogin() + " is gone"));
    }
}
