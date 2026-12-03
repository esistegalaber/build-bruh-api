package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.api.model.IOrganisation;
import com.egalaber.buildbruh.auth.api.model.IUser;
import com.egalaber.buildbruh.auth.domain.User;
import java.util.List;
import java.util.Map;

class UserMapper {
    private UserMapper() {}

    /** Stub: organisations (maps of login and avatarUrl) are not mapped yet; a placeholder is returned. */
    static IUser toApi(User user, List<Map<String, String>> organisations) {
        return new IUser(
                IUser.ProviderEnum.fromValue(user.getProvider()),
                user.getLogin(),
                user.getName(),
                user.getAvatarUrl(),
                List.of(new IOrganisation("not implemented", null)));
    }
}
