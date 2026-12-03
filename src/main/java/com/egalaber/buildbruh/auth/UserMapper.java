package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.api.model.IUser;
import com.egalaber.buildbruh.auth.domain.User;

class UserMapper {
    private UserMapper() {}

    static IUser toApi(User user) {
        return new IUser(
                IUser.ProviderEnum.fromValue(user.getProvider()), user.getLogin(), user.getName(), user.getAvatarUrl());
    }
}
