package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.api.TokenApi;
import com.egalaber.buildbruh.auth.api.model.ICreateToken;
import com.egalaber.buildbruh.auth.api.model.IToken;
import com.egalaber.buildbruh.auth.api.model.ITokenCreated;
import com.egalaber.buildbruh.auth.domain.Team;
import com.egalaber.buildbruh.auth.domain.Token;
import com.egalaber.buildbruh.auth.domain.User;
import com.egalaber.buildbruh.auth.service.CreatedToken;
import com.egalaber.buildbruh.auth.service.MembershipService;
import com.egalaber.buildbruh.auth.service.TokenService;
import com.egalaber.buildbruh.auth.service.UserService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implements {@link TokenApi}, which is generated from the user contract ({@code auth-openapi/build-bruh-user.yaml}).
 * {@link SecurityConfig} lets only signed-in sessions get here. A user acts on the Teams of the organisations in their
 * session: acting on one records them as its member (a member who never created a token still sees the Team's).
 * The methods are transactional because a token's Team and creator are loaded lazily.
 */
@RestController
@Transactional
class TokenEndpointImpl implements TokenApi {

    private static final Logger LOG = LoggerFactory.getLogger(TokenEndpointImpl.class);
    private static final int MAX_NAME_LENGTH = 100;

    private final UserService users;
    private final MembershipService memberships;
    private final TokenService tokens;

    TokenEndpointImpl(UserService users, MembershipService memberships, TokenService tokens) {
        this.users = users;
        this.memberships = memberships;
        this.tokens = tokens;
    }

    @Override
    public ITokenCreated createToken(ICreateToken request) {
        String name =
                request == null || request.name() == null ? "" : request.name().trim();
        if (request == null
                || request.organisation() == null
                || request.organisation().isBlank()) {
            throw TokenRequestException.invalid("The organisation is missing");
        }
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            throw TokenRequestException.invalid(
                    "The name must have 1 to " + MAX_NAME_LENGTH + " characters, not counting spaces around it");
        }
        Session session = session();
        Organisation organisation = session.organisation(request.organisation())
                .orElseThrow(() -> TokenRequestException.forbidden("You are not a member of the organisation "
                        + request.organisation() + ", or Build Bruh has not seen it at your last sign-in"));
        Team team = join(session, organisation);
        CreatedToken created = tokens.create(team, session.user(), name);
        LOG.info(
                "Token created: id={} team={} by={}",
                created.token().getId(),
                team.getLogin(),
                session.user().getLogin());
        return new ITokenCreated(toApi(created.token()), created.secret());
    }

    @Override
    public List<IToken> listTokens(String organisation) {
        Session session = session();
        Organisation listed = session.organisation(organisation)
                .orElseThrow(() -> TokenRequestException.forbidden("You are not a member of the organisation "
                        + organisation + ", or Build Bruh has not seen it at your last sign-in"));
        return tokens.byTeam(join(session, listed)).stream()
                .map(TokenEndpointImpl::toApi)
                .toList();
    }

    @Override
    public void revokeToken(Long id) {
        Session session = session();
        Token token = tokens.byId(id).orElseThrow(() -> TokenRequestException.notFound("No token with id " + id));
        // A token of another Team is answered like an unknown one, so it is not revealed
        Organisation organisation = session.organisation(token.getTeam())
                .orElseThrow(() -> TokenRequestException.notFound("No token with id " + id));
        join(session, organisation);
        boolean wasActive = token.getRevokedAt() == null;
        tokens.revoke(token);
        if (wasActive) {
            LOG.info("Token revoked: id={} by={}", token.getId(), session.user().getLogin());
        }
    }

    private static IToken toApi(Token token) {
        return new IToken(
                token.getId(),
                token.getName(),
                token.getPrefix(),
                token.getCreatedAt(),
                token.getCreatedBy().getLogin(),
                token.getRevokedAt());
    }

    /** The user of the session and the organisations their sign-in read, or a {@link NotSignedInException}. */
    private Session session() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof OAuth2AuthenticationToken token)
                || !(token.getPrincipal().getAttribute("id") instanceof Number id)) {
            throw new NotSignedInException("The session is not a sign-in with an identity provider");
        }
        String provider = token.getAuthorizedClientRegistrationId();
        User user = users.byProviderUserId(provider, id.longValue())
                .orElseThrow(() -> new NotSignedInException("The signed-in user is not stored any more"));
        return new Session(provider, user, organisations(token));
    }

    private static List<Organisation> organisations(OAuth2AuthenticationToken token) {
        List<Organisation> organisations = new ArrayList<>();
        if (token.getPrincipal().getAttribute(StoringOAuth2UserService.ORGANISATIONS) instanceof List<?> listed) {
            for (Object entry : listed) {
                if (entry instanceof Map<?, ?> organisation
                        && organisation.get("login") instanceof String login
                        && organisation.get("id") instanceof Long id) {
                    String avatarUrl = organisation.get("avatarUrl") instanceof String url ? url : null;
                    organisations.add(new Organisation(login, avatarUrl, id));
                }
            }
        }
        return organisations;
    }

    /** An organisation of the session. */
    private record Organisation(String login, String avatarUrl, long id) {}

    /** Records the Team of the organisation and the user's membership of it. */
    private Team join(Session session, Organisation organisation) {
        return memberships.join(
                session.user(), session.provider(), organisation.id(), organisation.login(), organisation.avatarUrl());
    }

    /** What the session says about the signed-in user: the provider they signed in with, and their organisations. */
    private record Session(String provider, User user, List<Organisation> organisations) {

        /** The organisation with this login, ignoring case. */
        Optional<Organisation> organisation(String login) {
            return organisations.stream()
                    .filter(organisation -> organisation.login().equalsIgnoreCase(login))
                    .findFirst();
        }

        /** The organisation a Team belongs to, if it is one of the session and of its provider. */
        Optional<Organisation> organisation(Team team) {
            return organisations.stream()
                    .filter(organisation ->
                            provider.equals(team.getProvider()) && organisation.id() == team.getProviderId())
                    .findFirst();
        }
    }
}
