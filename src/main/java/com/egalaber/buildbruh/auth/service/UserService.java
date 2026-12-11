package com.egalaber.buildbruh.auth.service;

import com.egalaber.buildbruh.auth.domain.User;
import com.egalaber.buildbruh.auth.repository.UserRepository;
import com.egalaber.buildbruh.auth.repository.UserSpecs;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Optional<User> byProviderUserId(String provider, long providerUserId) {
        return userRepository.findOne(UserSpecs.byProvider(provider).and(UserSpecs.byProviderUserId(providerUserId)));
    }

    /**
     * Records a sign-in: creates the user at their first one, and at every one overwrites login, name and avatar and
     * moves the last sign-in. The first-seen time stays.
     */
    public User signedIn(String provider, long providerUserId, String login, String name, String avatarUrl) {
        // The columns are timestamp(6): truncate to their precision so the value kept equals the value read back
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        User user = byProviderUserId(provider, providerUserId).orElseGet(() -> newUser(provider, providerUserId, now));
        user.setLogin(login);
        user.setName(name);
        user.setAvatarUrl(avatarUrl);
        user.setLastSignInAt(now);
        return userRepository.save(user);
    }

    // Stub of the task: the provider ids become text; replaces the numeric signatures
    public Optional<User> byProviderUserId(String provider, String providerUserId) {
        throw new UnsupportedOperationException("not implemented");
    }

    // Stub of the task: the provider ids become text; replaces the numeric signatures
    public User signedIn(String provider, String providerUserId, String login, String name, String avatarUrl) {
        throw new UnsupportedOperationException("not implemented");
    }

    private static User newUser(String provider, long providerUserId, Instant now) {
        User user = new User();
        user.setProvider(provider);
        user.setProviderUserId(providerUserId);
        user.setCreatedAt(now);
        return user;
    }
}
