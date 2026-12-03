package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.service.UserService;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.transaction.TransactionException;

/**
 * Loads the GitHub user as Spring does, then stores it. Storing here, before the sign-in succeeds, lets a database
 * error fail the sign-in. The principal stays what GitHub returned.
 */
class StoringOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    static final String USER_NOT_STORED = "user_not_stored";

    private final OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate;
    private final UserService users;

    StoringOAuth2UserService(UserService users) {
        this(new DefaultOAuth2UserService(), users);
    }

    StoringOAuth2UserService(OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate, UserService users) {
        this.delegate = delegate;
        this.users = users;
    }

    /** Stub: the organisations address is not used yet. */
    StoringOAuth2UserService(
            OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate, UserService users, String organisationsUri) {
        this(delegate, users);
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest request) throws OAuth2AuthenticationException {
        OAuth2User user = delegate.loadUser(request);
        store(request.getClientRegistration().getRegistrationId(), user.getAttributes());
        return user;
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
