package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.domain.User;
import com.egalaber.buildbruh.auth.service.MembershipService;
import com.egalaber.buildbruh.auth.service.UserService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.dao.DataAccessException;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.transaction.TransactionException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Loads the GitHub user as Spring does, then stores it. Storing here, before the sign-in succeeds, lets a database
 * error fail the sign-in. The principal holds what GitHub returned plus {@code organisations}: first the user's own
 * account, their Solo-Team (login, avatar URL and id from GitHub's user attributes), then the user's GitHub
 * organisations (login, avatar URL and GitHub's id of GitHub's first page, at most 30; one without a numeric id is
 * left out), read once here. If that call fails, only the Solo-Team is listed and the sign-in goes on. If it
 * succeeds, the user's memberships of GitHub Teams that neither the list nor the Solo-Team holds are removed; if it
 * fails, none is.
 */
class StoringOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    static final String USER_NOT_STORED = "user_not_stored";

    static final String ORGANISATIONS = "organisations";

    private static final Logger LOG = LoggerFactory.getLogger("com.egalaber.buildbruh.auth");
    private static final ParameterizedTypeReference<List<Map<String, Object>>> ORGANISATION_LIST =
            new ParameterizedTypeReference<>() {};

    private final OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate;
    private final UserService users;
    private final MembershipService memberships;
    private final String organisationsUri;
    private final RestClient github = RestClient.create();

    StoringOAuth2UserService(UserService users, MembershipService memberships, String organisationsUri) {
        this(new DefaultOAuth2UserService(), users, memberships, organisationsUri);
    }

    StoringOAuth2UserService(
            OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate,
            UserService users,
            MembershipService memberships,
            String organisationsUri) {
        this.delegate = delegate;
        this.users = users;
        this.memberships = memberships;
        this.organisationsUri = organisationsUri;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest request) throws OAuth2AuthenticationException {
        OAuth2User user = delegate.loadUser(request);
        String provider = request.getClientRegistration().getRegistrationId();
        User stored = store(provider, user.getAttributes());
        Map<String, Object> attributes = new LinkedHashMap<>(user.getAttributes());
        Map<String, Object> soloTeam = soloTeam(user.getAttributes());
        Organisations organisations = organisations(request.getAccessToken().getTokenValue());
        List<Map<String, Object>> entries = new ArrayList<>();
        entries.add(soloTeam);
        entries.addAll(organisations.entries());
        if (organisations.read()) {
            keepOnly(stored, provider, entries);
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

    /** The user's own GitHub account as an organisation entry; {@link #store} has checked that id and login are there. */
    private static Map<String, Object> soloTeam(Map<String, Object> attributes) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("login", attributes.get("login"));
        entry.put("avatarUrl", text(attributes.get("avatar_url")));
        entry.put("id", ((Number) attributes.get("id")).longValue());
        return entry;
    }

    /**
     * One request, GitHub's first page: a {@code Link} to more is ignored. Any failure gives an empty list and a
     * warning that names only the status or the exception class: never the token, the secret or the body.
     */
    private Organisations organisations(String accessToken) {
        try {
            List<Map<String, Object>> listed = github.get()
                    .uri(organisationsUri)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(ORGANISATION_LIST);
            List<Map<String, Object>> organisations = new ArrayList<>();
            for (Map<String, Object> organisation : listed == null ? List.<Map<String, Object>>of() : listed) {
                if (organisation != null
                        && organisation.get("login") instanceof String login
                        && wholeNumber(organisation.get("id")) instanceof Long id) {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("login", login);
                    entry.put("avatarUrl", text(organisation.get("avatar_url")));
                    entry.put("id", id);
                    organisations.add(entry);
                }
            }
            return new Organisations(organisations, true);
        } catch (RestClientResponseException e) {
            LOG.warn("GitHub organisations not read: {}", e.getStatusCode().value());
        } catch (RuntimeException e) {
            LOG.warn("GitHub organisations not read: {}", e.getClass().getSimpleName());
        }
        return new Organisations(new ArrayList<>(), false);
    }

    /** Removes the user's memberships of organisations GitHub didn't list, the Solo-Team apart. A database error fails the sign-in. */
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

    /** GitHub's organisations as read, and whether the call succeeded (a failed call reads as an empty list). */
    private record Organisations(List<Map<String, Object>> entries, boolean read) {}

    private static Long wholeNumber(Object value) {
        return value instanceof Integer || value instanceof Long ? ((Number) value).longValue() : null;
    }

    private User store(String provider, Map<String, Object> attributes) {
        if (!(attributes.get("id") instanceof Number id) || !(attributes.get("login") instanceof String login)) {
            throw notStored(null);
        }
        try {
            return users.signedIn(
                    provider, id.longValue(), login, text(attributes.get("name")), text(attributes.get("avatar_url")));
        } catch (DataAccessException | TransactionException e) {
            // Only the kind of failure travels on: its message may hold SQL and values
            throw notStored(e);
        }
    }

    private static String text(Object value) {
        return value instanceof String string ? string : null;
    }

    private static OAuth2AuthenticationException notStored(Exception cause) {
        OAuth2Error error = new OAuth2Error(USER_NOT_STORED);
        return cause == null
                ? new OAuth2AuthenticationException(error)
                : new OAuth2AuthenticationException(error, cause);
    }
}
