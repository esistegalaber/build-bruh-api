package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.service.MembershipService;
import com.egalaber.buildbruh.auth.service.UserService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
 * error fail the sign-in. The principal holds what GitHub returned plus {@code organisations}: the user's GitHub
 * organisations (login and avatar URL of GitHub's first page, at most 30), read once here. If that call fails, the
 * list is empty and the sign-in goes on.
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
        store(request.getClientRegistration().getRegistrationId(), user.getAttributes());
        Map<String, Object> attributes = new LinkedHashMap<>(user.getAttributes());
        attributes.put(ORGANISATIONS, organisations(request.getAccessToken().getTokenValue()));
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
     * One request, GitHub's first page: a {@code Link} to more is ignored. Any failure gives an empty list and a
     * warning that names only the status or the exception class: never the token, the secret or the body.
     */
    private List<Map<String, String>> organisations(String accessToken) {
        try {
            List<Map<String, Object>> listed = github.get()
                    .uri(organisationsUri)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(ORGANISATION_LIST);
            List<Map<String, String>> organisations = new ArrayList<>();
            for (Map<String, Object> organisation : listed == null ? List.<Map<String, Object>>of() : listed) {
                if (organisation != null && organisation.get("login") instanceof String login) {
                    Map<String, String> entry = new LinkedHashMap<>();
                    entry.put("login", login);
                    entry.put("avatarUrl", text(organisation.get("avatar_url")));
                    organisations.add(entry);
                }
            }
            return organisations;
        } catch (RestClientResponseException e) {
            LOG.warn("GitHub organisations not read: {}", e.getStatusCode().value());
        } catch (RuntimeException e) {
            LOG.warn("GitHub organisations not read: {}", e.getClass().getSimpleName());
        }
        return new ArrayList<>();
    }

    private void store(String provider, Map<String, Object> attributes) {
        if (!(attributes.get("id") instanceof Number id) || !(attributes.get("login") instanceof String login)) {
            throw notStored(null);
        }
        try {
            users.signedIn(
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
