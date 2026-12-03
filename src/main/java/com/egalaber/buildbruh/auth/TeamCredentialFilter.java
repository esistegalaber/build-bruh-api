package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.service.MembershipService;
import com.egalaber.buildbruh.auth.service.TokenService;
import com.egalaber.buildbruh.auth.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

/** Resolves the Team credential of an /api/v1 request. Stub: not implemented yet, and not registered anywhere. */
public class TeamCredentialFilter extends OncePerRequestFilter {

    public TeamCredentialFilter(TokenService tokens, UserService users, MembershipService memberships) {}

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        throw new UnsupportedOperationException("not implemented");
    }
}
