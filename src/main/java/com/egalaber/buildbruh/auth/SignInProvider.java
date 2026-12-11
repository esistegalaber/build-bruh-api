package com.egalaber.buildbruh.auth;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What differs between the identity providers of the sign-in: how the user is read from the provider's user attributes,
 * and what the provider says about the user's own account (the Solo-Team) and their organisations (GitHub
 * organisations, GitLab groups, Bitbucket workspaces). {@link StoringOAuth2UserService} runs the flow they share and
 * picks the provider by the client registration's id. The provider's ids are text: decimal numbers for GitHub and
 * GitLab, UUIDs for Bitbucket.
 */
interface SignInProvider {

    /** The id of the client registration, which is also the provider's name in the stored users and Teams. */
    String registrationId();

    /**
     * The user as the provider's user attributes tell them, or null if they have no usable id or login, which fails
     * the sign-in.
     */
    Profile profile(Map<String, Object> userAttributes);

    /**
     * Reads the user's Solo-Team and organisations with their access token. Throws an
     * {@link org.springframework.security.oauth2.core.OAuth2AuthenticationException} if the Solo-Team can't be told,
     * which fails the sign-in. A failed organisations call doesn't throw: see {@link Reading}.
     */
    Reading read(Profile profile, Map<String, Object> userAttributes, String accessToken);

    /** The user as the provider's attributes tell them: the id there, the login, the display name and the avatar URL. */
    record Profile(String id, String login, String name, String avatarUrl) {}

    /**
     * What a sign-in reads from the provider: the user's own account as an organisation entry (see {@link #entry}),
     * their Solo-Team, and their organisations.
     */
    record Reading(Map<String, Object> soloTeam, Organisations organisations) {}

    /**
     * The organisations as read, and whether the call succeeded (a failed call reads as an empty list).
     */
    record Organisations(List<Map<String, Object>> entries, boolean read) {}

    /** An organisation entry of the principal: the login, the avatar URL and the provider's id of it. */
    static Map<String, Object> entry(Object login, String avatarUrl, String id) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("login", login);
        entry.put("avatarUrl", avatarUrl);
        entry.put("id", id);
        return entry;
    }

    /** The user's id at the provider of this registration, from the principal's attributes; null if it has none. */
    static String userId(String registrationId, Map<String, Object> attributes) {
        return BitbucketSignInProvider.REGISTRATION_ID.equals(registrationId)
                ? BitbucketSignInProvider.userId(attributes)
                : numericUserId(attributes);
    }

    /** The {@code id} attribute of GitHub and GitLab users as decimal text, if it is a number. */
    static String numericUserId(Map<String, Object> attributes) {
        return attributes.get("id") instanceof Number id ? String.valueOf(id.longValue()) : null;
    }

    static String text(Object value) {
        return value instanceof String string ? string : null;
    }

    /** The value as the decimal text of a whole number, if it is an Integer or a Long, else null. */
    static String wholeNumber(Object value) {
        return value instanceof Integer || value instanceof Long ? String.valueOf(((Number) value).longValue()) : null;
    }
}
