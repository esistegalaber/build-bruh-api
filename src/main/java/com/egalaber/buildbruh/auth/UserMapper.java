package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.api.model.IOrganisation;
import com.egalaber.buildbruh.auth.api.model.IUser;
import com.egalaber.buildbruh.auth.domain.User;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

class UserMapper {
    private UserMapper() {}

    /** The stored user, and the organisations (maps of login and avatarUrl) sorted by login ignoring case. */
    static IUser toApi(User user, List<Map<String, String>> organisations) {
        return new IUser(
                IUser.ProviderEnum.fromValue(user.getProvider()),
                user.getLogin(),
                user.getName(),
                user.getAvatarUrl(),
                organisations.stream()
                        .map(organisation ->
                                new IOrganisation(organisation.get("login"), organisation.get("avatarUrl")))
                        .sorted(Comparator.comparing(IOrganisation::login, String.CASE_INSENSITIVE_ORDER))
                        .toList());
    }
}
