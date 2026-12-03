package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.api.UserApi;
import com.egalaber.buildbruh.auth.api.model.IUser;
import com.egalaber.buildbruh.auth.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implements {@link UserApi}, which is generated from the user contract ({@code auth-openapi/build-bruh-user.yaml}).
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
        if (!(authentication instanceof OAuth2AuthenticationToken token)
                || !(token.getPrincipal().getAttribute("id") instanceof Number id)) {
            throw new NotSignedInException("The session is not a sign-in with an identity provider");
        }
        return users.byProviderUserId(token.getAuthorizedClientRegistrationId(), id.longValue())
                .map(user -> UserMapper.toApi(user, null))
                .orElseThrow(() -> new NotSignedInException("The signed-in user is not stored any more"));
    }
}
