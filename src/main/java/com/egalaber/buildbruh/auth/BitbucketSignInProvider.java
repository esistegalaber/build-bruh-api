package com.egalaber.buildbruh.auth;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Bitbucket Cloud: the user is Bitbucket's user (id: the {@code uuid} with its braces, as returned; name: {@code
 * display_name}; avatar: the nested {@code links.avatar.href}). The organisations are the user's workspaces: one
 * request for at most 30, of which the personal one ({@code is_personal}), if there is any, is the Solo-Team, taken
 * from the same list: its slug is the Solo-Team's and the user's login, and it is not listed again. Without one, the
 * user's nickname is the login. The Solo-Team's id is the user's uuid, as a workspace's uuid is the Team's of an
 * ordinary workspace. A workspace whose slug equals the Solo-Team's login ignoring case is left out and logged, so
 * that no two Teams of a user share a login.
 */
class BitbucketSignInProvider implements SignInProvider {

    static final String REGISTRATION_ID = "bitbucket";
    static final int MAX_WORKSPACES = 30;

    private static final Logger LOG = LoggerFactory.getLogger("com.egalaber.buildbruh.auth");
    private static final ParameterizedTypeReference<Map<String, Object>> PAGE = new ParameterizedTypeReference<>() {};

    private final String workspacesUri;
    private final RestClient bitbucket = RestClient.create();

    BitbucketSignInProvider(String workspacesUri) {
        this.workspacesUri = workspacesUri;
    }

    @Override
    public String registrationId() {
        return REGISTRATION_ID;
    }

    /** The user's uuid: the name attribute of the registration. */
    static String userId(Map<String, Object> attributes) {
        return SignInProvider.text(attributes.get("uuid"));
    }

    /** The user's nickname is the login until the workspaces tell the Solo-Team's. */
    @Override
    public Profile profile(Map<String, Object> userAttributes) {
        String id = userId(userAttributes);
        if (id == null || !(userAttributes.get("nickname") instanceof String nickname)) {
            return null;
        }
        return new Profile(
                id,
                nickname,
                SignInProvider.text(userAttributes.get("display_name")),
                avatarOf(userAttributes.get("links")));
    }

    /**
     * One request, Bitbucket's first page of the user's workspaces. Any failure lists the Solo-Team only, named by the
     * nickname, and reads as not read, with a warning that names only the status or the exception class: never the
     * token, the secret or the body.
     */
    @Override
    public Reading read(Profile profile, Map<String, Object> userAttributes, String accessToken) {
        List<Workspace> workspaces = new ArrayList<>();
        boolean read = true;
        try {
            workspaces.addAll(workspaces(accessToken));
        } catch (RestClientResponseException e) {
            LOG.warn("Bitbucket workspaces not read: {}", e.getStatusCode().value());
            read = false;
        } catch (RuntimeException e) {
            LOG.warn("Bitbucket workspaces not read: {}", e.getClass().getSimpleName());
            read = false;
        }
        Workspace personal =
                workspaces.stream().filter(Workspace::personal).findFirst().orElse(null);
        String login = personal == null ? profile.login() : personal.slug();
        List<Map<String, Object>> entries = new ArrayList<>();
        for (Workspace workspace : workspaces) {
            if (workspace == personal) {
                continue;
            }
            if (workspace.slug().equalsIgnoreCase(login)) {
                LOG.warn("Bitbucket workspace {} left out: its slug equals the Solo-Team {}", workspace.slug(), login);
                continue;
            }
            entries.add(SignInProvider.entry(workspace.slug(), workspace.avatarUrl(), workspace.uuid()));
        }
        return new Reading(
                SignInProvider.entry(login, profile.avatarUrl(), profile.id()), new Organisations(entries, read));
    }

    private List<Workspace> workspaces(String accessToken) {
        URI uri = UriComponentsBuilder.fromUriString(workspacesUri)
                .queryParam("pagelen", MAX_WORKSPACES)
                .build()
                .toUri();
        Map<String, Object> page = bitbucket
                .get()
                .uri(uri)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .retrieve()
                .body(PAGE);
        List<Workspace> workspaces = new ArrayList<>();
        if (page != null && page.get("values") instanceof List<?> values) {
            for (Object access : values) {
                if (access instanceof Map<?, ?> entry
                        && entry.get("workspace") instanceof Map<?, ?> workspace
                        && workspace.get("slug") instanceof String slug
                        && workspace.get("uuid") instanceof String uuid) {
                    workspaces.add(new Workspace(
                            slug,
                            uuid,
                            avatarOf(workspace.get("links")),
                            Boolean.TRUE.equals(workspace.get("is_personal"))));
                }
            }
        }
        return workspaces;
    }

    /** The avatar of a Bitbucket object: its {@code links.avatar.href}, if it has one. */
    private static String avatarOf(Object links) {
        return links instanceof Map<?, ?> map
                        && map.get("avatar") instanceof Map<?, ?> avatar
                        && avatar.get("href") instanceof String href
                ? href
                : null;
    }

    private record Workspace(String slug, String uuid, String avatarUrl, boolean personal) {}
}
