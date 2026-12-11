package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.domain.Team;
import com.egalaber.buildbruh.auth.domain.User;
import com.egalaber.buildbruh.auth.service.MembershipService;
import com.egalaber.buildbruh.auth.service.UserService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;

/**
 * What the session says about the signed-in user: the provider they signed in with, the user as Build Bruh stores
 * them, and the organisations their sign-in read.
 */
record SignedInSession(String provider, User user, List<Organisation> organisations) {

    /** An organisation of the session. */
    record Organisation(String login, String avatarUrl, String id) {}

    /** The session of this authentication, or a {@link NotSignedInException} if it is not a stored user's sign-in. */
    static SignedInSession of(Authentication authentication, UserService users) {
        if (!(authentication instanceof OAuth2AuthenticationToken token)) {
            throw new NotSignedInException("The session is not a sign-in with an identity provider");
        }
        String provider = token.getAuthorizedClientRegistrationId();
        String id = SignInProvider.userId(provider, token.getPrincipal().getAttributes());
        if (id == null) {
            throw new NotSignedInException("The session is not a sign-in with an identity provider");
        }
        User user = users.byProviderUserId(provider, id)
                .orElseThrow(() -> new NotSignedInException("The signed-in user is not stored any more"));
        return new SignedInSession(provider, user, organisations(token));
    }

    private static List<Organisation> organisations(OAuth2AuthenticationToken token) {
        List<Organisation> organisations = new ArrayList<>();
        if (token.getPrincipal().getAttribute(StoringOAuth2UserService.ORGANISATIONS) instanceof List<?> listed) {
            for (Object entry : listed) {
                if (entry instanceof Map<?, ?> organisation
                        && organisation.get("login") instanceof String login
                        && organisation.get("id") instanceof String id) {
                    String avatarUrl = organisation.get("avatarUrl") instanceof String url ? url : null;
                    organisations.add(new Organisation(login, avatarUrl, id));
                }
            }
        }
        return organisations;
    }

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
                        provider.equals(team.getProvider()) && organisation.id().equals(team.getProviderId()))
                .findFirst();
    }

    /**
     * Records the Team of the organisation and the user's membership of it. Sign-in already did this for every
     * listed organisation ({@link StoringOAuth2UserService}); this is the fallback for a session that lacks them.
     */
    Team join(MembershipService memberships, Organisation organisation) {
        return memberships.join(user, provider, organisation.id(), organisation.login(), organisation.avatarUrl());
    }
}
