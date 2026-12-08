package com.egalaber.buildbruh.auth;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What differs between the identity providers of the sign-in: the attribute that holds the user's login, the Solo-Team
 * and the list of organisations (GitHub organisations, GitLab groups). {@link StoringOAuth2UserService} runs the flow
 * they share and picks the provider by the client registration's id.
 */
interface SignInProvider {

    /** The id of the client registration, which is also the provider's name in the stored users and Teams. */
    String registrationId();

    /** The name of the user attribute that holds the user's login. */
    String loginAttribute();

    /**
     * The user's own account as an organisation entry (see {@link #entry}): their Solo-Team. The attributes have an
     * id and a login. Throws an {@link org.springframework.security.oauth2.core.OAuth2AuthenticationException} if the
     * Solo-Team can't be told, which fails the sign-in.
     */
    Map<String, Object> soloTeam(Map<String, Object> userAttributes, String accessToken);

    /**
     * The user's organisations as entries, read with their access token. A failure doesn't throw: it gives an empty
     * list and {@code read == false}.
     */
    Organisations organisations(String accessToken);

    /** The organisations as read, and whether the call succeeded (a failed call reads as an empty list). */
    record Organisations(List<Map<String, Object>> entries, boolean read) {}

    /** An organisation entry of the principal: the login, the avatar URL and the provider's id of it. */
    static Map<String, Object> entry(Object login, String avatarUrl, long id) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("login", login);
        entry.put("avatarUrl", avatarUrl);
        entry.put("id", id);
        return entry;
    }

    static String text(Object value) {
        return value instanceof String string ? string : null;
    }

    /** The value as a Long if it is an Integer or a Long, else null. */
    static Long wholeNumber(Object value) {
        return value instanceof Integer || value instanceof Long ? ((Number) value).longValue() : null;
    }
}
