package com.github.powfyy.investo.profile.internal.service;

import com.github.powfyy.investo.profile.api.UserApi;
import com.github.powfyy.investo.profile.api.UserCredentials;
import com.github.powfyy.investo.profile.api.rest.UserController;
import com.github.powfyy.investo.profile.api.rest.dto.UserPatchDto;
import com.github.powfyy.investo.profile.internal.entity.UserEntity;
import com.github.powfyy.investo.profile.internal.mapper.UserMapper;
import com.github.powfyy.investo.profile.internal.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

/**
 * Реализует операции с учётными записями, оставляя JPA-сущности внутри модуля профиля.
 */
@Service
public class UserService implements UserApi {

    private final UserRepository users;
    private final UserMapper mapper;

    public UserService(UserRepository users, UserMapper mapper) {
        this.mapper = mapper;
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
    public Optional<UserCredentials> lockActive(UUID userId) {
        return users.findByIdAndActiveTrue(userId)
            .map(user -> new UserCredentials(user.getId(), user.getPasswordHash(), true));
    }

    @Override
    @Transactional
    public void updatePassword(UUID userId, String passwordHash) {
        activeUser(userId).setPasswordHash(passwordHash);
    }

    private UserEntity activeUser(UUID id) {
        return users.findById(id).filter(UserEntity::isActive)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    public UserController.Profile profile(UUID id) {
        return mapper.toProfile(activeUser(id));
    }

    @Transactional
    public UserController.Profile patch(UUID id, UserPatchDto request) {
        var user = activeUser(id);
        mapper.patch(request, user);
        return mapper.toProfile(user);
    }

    @Override
    public boolean isActive(UUID userId) {
        return users.existsByIdAndActiveTrue(userId);
    }
}
