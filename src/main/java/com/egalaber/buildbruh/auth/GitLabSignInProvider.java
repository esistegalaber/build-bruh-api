package com.egalaber.buildbruh.auth;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * GitLab.com: the Solo-Team is the user's personal namespace, whose id comes from GitLab's namespaces and shares its
 * id space with the groups (a user's own id doesn't: it could equal a group's). The organisations are the user's
 * top-level groups: one request for at most 30, of the ones they are a member of (any access level).
 */
class GitLabSignInProvider implements SignInProvider {

    static final String REGISTRATION_ID = "gitlab";
    static final String NAMESPACE_NOT_READ = "namespace_not_read";

    private static final Logger LOG = LoggerFactory.getLogger("com.egalaber.buildbruh.auth");
    private static final ParameterizedTypeReference<List<Map<String, Object>>> GROUP_LIST =
            new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<Map<String, Object>> NAMESPACE =
            new ParameterizedTypeReference<>() {};

    private final String groupsUri;
    private final String namespacesBase;
    private final RestClient gitlab = RestClient.create();

    /** The namespaces are asked at {@code /api/v4/namespaces/<username>} on the origin of the groups address. */
    GitLabSignInProvider(String groupsUri) {
        this.groupsUri = groupsUri;
        URI groups = URI.create(groupsUri);
        this.namespacesBase = UriComponentsBuilder.newInstance()
                .scheme(groups.getScheme())
                .host(groups.getHost())
                .port(groups.getPort())
                .path("/api/v4/namespaces/{username}")
                .build()
                .toUriString();
    }

    @Override
    public String registrationId() {
        return REGISTRATION_ID;
    }

    @Override
    public Profile profile(Map<String, Object> userAttributes) {
        String id = SignInProvider.numericUserId(userAttributes);
        if (id == null || !(userAttributes.get("username") instanceof String username)) {
            return null;
        }
        return new Profile(
                id,
                username,
                SignInProvider.text(userAttributes.get("name")),
                SignInProvider.text(userAttributes.get("avatar_url")));
    }

    @Override
    public Reading read(Profile profile, Map<String, Object> userAttributes, String accessToken) {
        return new Reading(soloTeam(userAttributes, accessToken), organisations(accessToken));
    }

    /**
     * Asks GitLab for the namespace of the user's username. A failed call or an answer without a numeric id fails
     * the sign-in with {@link #NAMESPACE_NOT_READ}; the error names only the status or the exception class.
     */
    Map<String, Object> soloTeam(Map<String, Object> userAttributes, String accessToken) {
        String username = (String) userAttributes.get("username");
        try {
            URI uri = UriComponentsBuilder.fromUriString(namespacesBase)
                    .encode()
                    .buildAndExpand(username)
                    .toUri();
            Map<String, Object> namespace = gitlab.get()
                    .uri(uri)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(NAMESPACE);
            if (namespace != null && SignInProvider.wholeNumber(namespace.get("id")) instanceof String id) {
                return SignInProvider.entry(username, SignInProvider.text(userAttributes.get("avatar_url")), id);
            }
            throw namespaceNotRead("no id");
        } catch (RestClientResponseException e) {
            throw namespaceNotRead(String.valueOf(e.getStatusCode().value()));
        } catch (OAuth2AuthenticationException e) {
            throw e;
        } catch (RuntimeException e) {
            throw namespaceNotRead(e.getClass().getSimpleName());
        }
    }

    private static OAuth2AuthenticationException namespaceNotRead(String reason) {
        LOG.warn("GitLab namespace not read: {}", reason);
        return new OAuth2AuthenticationException(
                new OAuth2Error(NAMESPACE_NOT_READ, "GitLab namespace not read", null));
    }

    /**
     * One request, the first page of the top-level groups: the group's path is the login. Any failure gives an empty
     * list and a warning that names only the status or the exception class: never the token, the secret or the body.
     */
    Organisations organisations(String accessToken) {
        try {
            URI uri = UriComponentsBuilder.fromUriString(groupsUri)
                    .queryParam("top_level_only", "true")
                    .queryParam("min_access_level", "10")
                    .queryParam("per_page", "30")
                    .build()
                    .toUri();
            List<Map<String, Object>> listed = gitlab.get()
                    .uri(uri)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(GROUP_LIST);
            List<Map<String, Object>> groups = new ArrayList<>();
            for (Map<String, Object> group : listed == null ? List.<Map<String, Object>>of() : listed) {
                if (group != null
                        && group.get("path") instanceof String path
                        && SignInProvider.wholeNumber(group.get("id")) instanceof String id) {
                    groups.add(SignInProvider.entry(path, SignInProvider.text(group.get("avatar_url")), id));
                }
            }
            return new Organisations(groups, true);
        } catch (RestClientResponseException e) {
            LOG.warn("GitLab groups not read: {}", e.getStatusCode().value());
        } catch (RuntimeException e) {
            LOG.warn("GitLab groups not read: {}", e.getClass().getSimpleName());
        }
        return new Organisations(new ArrayList<>(), false);
    }
}
