package com.egalaber.buildbruh.auth.service;

import com.egalaber.buildbruh.auth.domain.Team;
import com.egalaber.buildbruh.auth.domain.Token;
import com.egalaber.buildbruh.auth.domain.User;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Stub: stands in for the TokenService until it is implemented. */
@Service
public class TokenService {
    public CreatedToken create(Team team, User creator, String name) {
        throw new UnsupportedOperationException("not implemented");
    }

    public List<Token> byTeam(Team team) {
        throw new UnsupportedOperationException("not implemented");
    }

    public void revoke(Token token) {
        throw new UnsupportedOperationException("not implemented");
    }

    public Optional<Token> active(String secret) {
        throw new UnsupportedOperationException("not implemented");
    }
}
