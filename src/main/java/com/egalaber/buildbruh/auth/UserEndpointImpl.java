package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.api.UserApi;
import com.egalaber.buildbruh.auth.api.model.IUser;
import com.egalaber.buildbruh.auth.service.UserService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implements {@link UserApi}, which is generated from build-bruh-contract ({@code auth-openapi/build-bruh-user.yaml}).
 * {@link SecurityConfig} lets only signed-in sessions get here.
 */
@RestController
class UserEndpointImpl implements UserApi {
    private final UserService users;

    UserEndpointImpl(UserService users) {
        this.users = users;
    }

    @Override
    public IUser getSignedInUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof OAuth2AuthenticationToken token)) {
            throw new NotSignedInException("The session is not a sign-in with an identity provider");
        }
        String provider = token.getAuthorizedClientRegistrationId();
        String id = SignInProvider.userId(provider, token.getPrincipal().getAttributes());
        if (id == null) {
            throw new NotSignedInException("The session is not a sign-in with an identity provider");
        }
        return users.byProviderUserId(provider, id)
                .map(user -> UserMapper.toApi(user, organisations(token)))
                .orElseThrow(() -> new NotSignedInException("The signed-in user is not stored any more"));
    }

    /**
     * Never reached: the generated {@link UserApi} demands it, but Spring Security's logout (see {@link SecurityConfig})
     * answers {@code POST /api/auth/logout} first, in the filter chain.
     */
    @Override
    public void signOut() {
        throw new UnsupportedOperationException("POST /api/auth/logout is answered by the security filter chain");
    }

    /** The organisations read at sign-in, kept in the session's principal; none if the principal holds none. */
    private static List<Map<String, String>> organisations(OAuth2AuthenticationToken token) {
        List<Map<String, String>> organisations = new ArrayList<>();
        if (token.getPrincipal().getAttribute(StoringOAuth2UserService.ORGANISATIONS) instanceof List<?> listed) {
            for (Object entry : listed) {
                if (entry instanceof Map<?, ?> organisation && organisation.get("login") instanceof String login) {
                    Map<String, String> copy = new HashMap<>();
                    copy.put("login", login);
                    copy.put("avatarUrl", organisation.get("avatarUrl") instanceof String url ? url : null);
                    organisations.add(copy);
                }
            }
        }
        return organisations;
    }
}
