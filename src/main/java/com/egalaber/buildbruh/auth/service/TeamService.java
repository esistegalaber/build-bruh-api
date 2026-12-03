package com.egalaber.buildbruh.auth.service;

import com.egalaber.buildbruh.auth.domain.Team;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Stub: stands in for the Team service until it is implemented. */
@Service
public class TeamService {

    public Optional<Team> byProviderId(String provider, long providerId) {
        throw new UnsupportedOperationException("not implemented");
    }

    public Team seen(String provider, long providerId, String login, String avatarUrl) {
        throw new UnsupportedOperationException("not implemented");
    }
}
