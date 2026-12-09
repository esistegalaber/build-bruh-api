package com.egalaber.buildbruh.auth;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * GitHub: the Solo-Team is the user's own account (login, avatar URL and id from GitHub's user attributes), the
 * organisations are GitHub's first page (at most 30) of the user's organisations.
 */
class GitHubSignInProvider implements SignInProvider {

    static final String REGISTRATION_ID = "github";

    private static final Logger LOG = LoggerFactory.getLogger("com.egalaber.buildbruh.auth");
    private static final ParameterizedTypeReference<List<Map<String, Object>>> ORGANISATION_LIST =
            new ParameterizedTypeReference<>() {};

    private final String organisationsUri;
    private final RestClient github = RestClient.create();

    GitHubSignInProvider(String organisationsUri) {
        this.organisationsUri = organisationsUri;
    }

    @Override
    public String registrationId() {
        return REGISTRATION_ID;
    }

    @Override
    public String loginAttribute() {
        return "login";
    }

    /** The attributes have been checked for an id and a login. */
    @Override
    public Map<String, Object> soloTeam(Map<String, Object> userAttributes, String accessToken) {
        return SignInProvider.entry(
                userAttributes.get("login"),
                SignInProvider.text(userAttributes.get("avatar_url")),
                ((Number) userAttributes.get("id")).longValue());
    }

    /**
     * One request, GitHub's first page: a {@code Link} to more is ignored. Any failure gives an empty list and a
     * warning that names only the status or the exception class: never the token, the secret or the body.
     */
    @Override
    public Organisations organisations(String accessToken) {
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
                        && SignInProvider.wholeNumber(organisation.get("id")) instanceof Long id) {
                    organisations.add(
                            SignInProvider.entry(login, SignInProvider.text(organisation.get("avatar_url")), id));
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
}
