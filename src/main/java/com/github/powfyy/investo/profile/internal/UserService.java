package com.github.powfyy.investo.profile.internal;

import com.github.powfyy.investo.profile.api.UserApi;
import com.github.powfyy.investo.profile.api.UserCredentials;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/** Реализует операции с учётными записями, оставляя JPA-сущности внутри модуля профиля. */
@Service
class UserService implements UserApi {

    private final UserRepository users;

    UserService(UserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional
    public Optional<UUID> createIfAbsent(String email, String passwordHash) {
        UUID id = UUID.randomUUID();
        return users.insertIfAbsent(id, email, passwordHash) == 1 ? Optional.of(id) : Optional.empty();
    }

    @Override
    public Optional<UserCredentials> findCredentials(String email) {
        return users.findByEmail(email)
            .map(user -> new UserCredentials(user.getId(), user.getPasswordHash(), user.isActive()));
    }

    @Override
    public boolean isActive(UUID userId) {
        return users.existsByIdAndActiveTrue(userId);
    }
}
