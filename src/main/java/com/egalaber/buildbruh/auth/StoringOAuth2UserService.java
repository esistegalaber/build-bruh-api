package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.domain.User;
import com.egalaber.buildbruh.auth.service.MembershipService;
import com.egalaber.buildbruh.auth.service.UserService;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.dao.DataAccessException;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.transaction.TransactionException;

/**
 * Loads the user as Spring does, then stores it. Storing here, before the sign-in succeeds, lets a database error fail
 * the sign-in. The identity provider (GitHub or GitLab) is picked by the client registration's id: it names the login
 * attribute, the Solo-Team and the organisations (GitHub organisations, GitLab groups). The principal holds what the
 * provider returned plus {@code organisations}: first the user's own account, their Solo-Team, then the user's
 * organisations (login, avatar URL and the provider's id of the provider's first page, at most 30; one without a
 * numeric id is left out), read once here. If that call fails, only the Solo-Team is listed and the sign-in goes on. If
 * it succeeds, the user's memberships of that provider's Teams that neither the list nor the Solo-Team holds are
 * removed; if it fails, none is. The user is joined to every listed entry (see {@link MembershipService#join}), so the
 * session's Teams exist before its first request. A Solo-Team that can't be told fails the sign-in (see {@link SignInProvider}).
 */
class StoringOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    static final String USER_NOT_STORED = "user_not_stored";
    static final String UNKNOWN_PROVIDER = "unknown_provider";

    static final String ORGANISATIONS = "organisations";

    private final OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate;
    private final UserService users;
    private final MembershipService memberships;
    private final Map<String, SignInProvider> providers = new HashMap<>();

    StoringOAuth2UserService(UserService users, MembershipService memberships, Collection<SignInProvider> providers) {
        this(new DefaultOAuth2UserService(), users, memberships, providers);
    }

    StoringOAuth2UserService(
            OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate,
            UserService users,
            MembershipService memberships,
            Collection<SignInProvider> providers) {
        this.delegate = delegate;
        this.users = users;
        this.memberships = memberships;
        providers.forEach(provider -> this.providers.put(provider.registrationId(), provider));
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest request) throws OAuth2AuthenticationException {
        String registrationId = request.getClientRegistration().getRegistrationId();
        SignInProvider provider = providers.get(registrationId);
        if (provider == null) {
            throw new OAuth2AuthenticationException(new OAuth2Error(UNKNOWN_PROVIDER));
        }
        OAuth2User user = delegate.loadUser(request);
        String accessToken = request.getAccessToken().getTokenValue();
        User stored = store(registrationId, provider.loginAttribute(), user.getAttributes());
        Map<String, Object> attributes = new LinkedHashMap<>(user.getAttributes());
        Map<String, Object> soloTeam = provider.soloTeam(user.getAttributes(), accessToken);
        SignInProvider.Organisations organisations = provider.organisations(accessToken);
        List<Map<String, Object>> entries = new ArrayList<>();
        entries.add(soloTeam);
        entries.addAll(organisations.entries());
        join(stored, registrationId, entries);
        if (organisations.read()) {
            keepOnly(stored, registrationId, entries);
        }
        attributes.put(ORGANISATIONS, entries);
        return new DefaultOAuth2User(user.getAuthorities(), attributes, nameAttributeKey(request));
    }

    private static String nameAttributeKey(OAuth2UserRequest request) {
        String key = request.getClientRegistration()
                .getProviderDetails()
                .getUserInfoEndpoint()
                .getUserNameAttributeName();
        return key == null ? "id" : key;
    }

    /**
     * Records the Team and the user's membership of every entry, the Solo-Team first, so that a session's first
     * requests find them. A database error fails the sign-in.
     */
    private void join(User stored, String provider, List<Map<String, Object>> entries) {
        try {
            for (Map<String, Object> entry : entries) {
                memberships.join(
                        stored,
                        provider,
                        (Long) entry.get("id"),
                        (String) entry.get("login"),
                        SignInProvider.text(entry.get("avatarUrl")));
            }
        } catch (DataAccessException | TransactionException e) {
            throw notStored(e);
        }
    }

    /** Removes the user's memberships of organisations the provider didn't list, the Solo-Team apart. A database error fails the sign-in. */
    private void keepOnly(User stored, String provider, List<Map<String, Object>> organisations) {
        Set<Long> ids = new HashSet<>();
        for (Map<String, Object> organisation : organisations) {
            ids.add((Long) organisation.get("id"));
        }
        try {
            memberships.keepOnly(stored, provider, ids);
        } catch (DataAccessException | TransactionException e) {
            throw notStored(e);
        }
    }

    private User store(String provider, String loginAttribute, Map<String, Object> attributes) {
        if (!(attributes.get("id") instanceof Number id) || !(attributes.get(loginAttribute) instanceof String login)) {
            throw notStored(null);
        }
        try {
            return users.signedIn(
                    provider,
                    id.longValue(),
                    login,
                    SignInProvider.text(attributes.get("name")),
                    SignInProvider.text(attributes.get("avatar_url")));
        } catch (DataAccessException | TransactionException e) {
            // Only the kind of failure travels on: its message may hold SQL and values
            throw notStored(e);
        }
    }

    private static OAuth2AuthenticationException notStored(Exception cause) {
        OAuth2Error error = new OAuth2Error(USER_NOT_STORED);
        return cause == null
                ? new OAuth2AuthenticationException(error)
                : new OAuth2AuthenticationException(error, cause);
    }
}
