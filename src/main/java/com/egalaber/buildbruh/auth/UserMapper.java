package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.api.model.IOrganisation;
import com.egalaber.buildbruh.auth.api.model.IUser;
import com.egalaber.buildbruh.auth.domain.User;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

class UserMapper {
    private UserMapper() {}

    /**
     * The stored user, and the organisations (maps of login and avatarUrl): the Solo-Team first (the one whose login
     * is the user's, else the first of the list), the rest sorted by login ignoring case.
     */
    static IUser toApi(User user, List<Map<String, String>> organisations) {
        List<IOrganisation> all = organisations.stream()
                .map(organisation -> new IOrganisation(organisation.get("login"), organisation.get("avatarUrl")))
                .toList();
        int solo = IntStream.range(0, all.size())
                .filter(i -> all.get(i).login().equalsIgnoreCase(user.getLogin()))
                .findFirst()
                .orElse(0);
        List<IOrganisation> ordered = new ArrayList<>();
        if (!all.isEmpty()) {
            ordered.add(all.get(solo));
        }
        IntStream.range(0, all.size())
                .filter(i -> i != solo)
                .mapToObj(all::get)
                .sorted(Comparator.comparing(IOrganisation::login, String.CASE_INSENSITIVE_ORDER))
                .forEach(ordered::add);
        return new IUser(
                IUser.ProviderEnum.fromValue(user.getProvider()),
                user.getLogin(),
                user.getName(),
                user.getAvatarUrl(),
                List.copyOf(ordered));
    }
}
