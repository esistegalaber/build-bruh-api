package com.egalaber.buildbruh.auth.service;

import com.egalaber.buildbruh.auth.domain.Team;
import com.egalaber.buildbruh.auth.domain.User;
import jakarta.transaction.Transactional;
import java.util.Set;
import org.springframework.stereotype.Service;

/** Stub: only here so the tests compile. */
@Service
@Transactional
public class MembershipService {

    public Team join(User user, String provider, long organisationId, String login, String avatarUrl) {
        throw new UnsupportedOperationException("not implemented");
    }

    public boolean isMember(User user, Team team) {
        throw new UnsupportedOperationException("not implemented");
    }

    public void keepOnly(User user, String provider, Set<Long> organisationIds) {
        throw new UnsupportedOperationException("not implemented");
    }
}
