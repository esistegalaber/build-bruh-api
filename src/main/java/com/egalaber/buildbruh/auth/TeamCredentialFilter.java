package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.api.model.IExceptionInfo;
import com.egalaber.buildbruh.auth.domain.Team;
import com.egalaber.buildbruh.auth.service.MembershipService;
import com.egalaber.buildbruh.auth.service.TokenService;
import com.egalaber.buildbruh.auth.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * Resolves the Team an /api/v1 request acts for and puts it in Spring Security's context as a
 * {@link TeamAuthentication} while the rest of the chain runs. Every other request goes through untouched.
 *
 * <ul>
 *   <li>With an {@code Authorization} header, it alone decides: a Bearer token that is active means its Team, anything
 *       else is refused, whatever the session and {@code X-Build-Bruh-Team} say.
 *   <li>Without one, a session needs {@code X-Build-Bruh-Team} naming (ignoring case) one of its organisations; the
 *       user then becomes a member of that organisation's Team, which is created if missing. Sign-in normally did
 *       both already ({@link StoringOAuth2UserService}), so this is the fallback for a session from before that.
 * </ul>
 *
 * A refusal answers {@code 401} with an {@link IExceptionInfo} (key {@code unauthorized}) and logs one DEBUG line with
 * its reason, never the secret.
 */
public class TeamCredentialFilter extends OncePerRequestFilter {

    static final String TEAM_HEADER = "X-Build-Bruh-Team";

    private static final Logger LOG = LoggerFactory.getLogger(TeamCredentialFilter.class);
    private static final String BEARER = "Bearer";
    private static final int MAX_ECHOED_LENGTH = 100;
    // The same matcher as the authorization rule of SecurityConfig: it reads the path like Spring MVC (path parameters
    // such as ;x=y removed), so a path can't look outside /api/v1 to this filter and inside it to the controllers
    private static final RequestMatcher API_V1 =
            PathPatternRequestMatcher.withDefaults().matcher(SecurityConfig.API_PATHS);
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final TokenService tokens;
    private final UserService users;
    private final MembershipService memberships;

    public TeamCredentialFilter(TokenService tokens, UserService users, MembershipService memberships) {
        this.tokens = tokens;
        this.users = users;
        this.memberships = memberships;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !API_V1.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        TeamAuthentication authentication;
        try {
            authentication = resolve(request);
        } catch (Refusal refusal) {
            refuse(request, response, refusal.getMessage());
            return;
        }
        // A context of its own: the session's context is the very object the session stores, which must keep the
        // sign-in, not the Team of one request
        SecurityContext previous = SecurityContextHolder.getContext();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        try {
            filterChain.doFilter(request, response);
        } finally {
            SecurityContextHolder.setContext(previous);
        }
    }

    private TeamAuthentication resolve(HttpServletRequest request) {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization != null) {
            return byToken(authorization);
        }
        Authentication session = SecurityContextHolder.getContext().getAuthentication();
        if (!(session instanceof OAuth2AuthenticationToken)) {
            throw new Refusal("No credential");
        }
        return bySession(session, request.getHeader(TEAM_HEADER));
    }

    private TeamAuthentication byToken(String authorization) {
        String[] parts = authorization.trim().split("\\s+", 2);
        if (!BEARER.equalsIgnoreCase(parts[0])) {
            throw new Refusal("Not a Bearer token");
        }
        String secret = parts.length > 1 ? parts[1].trim() : "";
        Team team = tokens.activeTeam(secret).orElseThrow(() -> new Refusal("Unknown or revoked token"));
        return new TeamAuthentication(team, null);
    }

    private TeamAuthentication bySession(Authentication authentication, String login) {
        SignedInSession session;
        try {
            session = SignedInSession.of(authentication, users);
        } catch (NotSignedInException e) {
            throw new Refusal(e.getMessage());
        }
        if (login == null || login.isBlank()) {
            throw new Refusal(TEAM_HEADER + " is missing");
        }
        String named = login.trim();
        SignedInSession.Organisation organisation =
                session.organisation(named).orElseThrow(() -> new Refusal("Not a member of Team " + shortened(named)));
        return new TeamAuthentication(session.join(memberships, organisation), session.user());
    }

    private static String shortened(String text) {
        return text.length() <= MAX_ECHOED_LENGTH ? text : text.substring(0, MAX_ECHOED_LENGTH) + "...";
    }

    private static void refuse(HttpServletRequest request, HttpServletResponse response, String reason)
            throws IOException {
        LOG.debug("Unauthorized: {} {} {}", reason, request.getMethod(), request.getRequestURI());
        IExceptionInfo body =
                new IExceptionInfo(IExceptionInfo.KeyEnum.UNAUTHORIZED, "Your request was not authorized.", reason);
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(JSON.writeValueAsString(body));
    }

    /** Why a request has no Team; its message is the reason given to the client, so it never holds a secret. */
    private static final class Refusal extends RuntimeException {

        Refusal(String reason) {
            super(reason, null, false, false);
        }
    }
}
