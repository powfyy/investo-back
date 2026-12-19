package com.github.powfyy.investo.auth.internal.service;

import com.github.powfyy.investo.auth.api.rest.dto.TokensDto;
import com.github.powfyy.investo.profile.api.UserApi;
import com.github.powfyy.investo.profile.api.UserCredentials;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/** Управляет регистрацией, входом, обновлением токенов и выходом пользователя. */
@Service
public class AuthService {

    private final UserApi users;
    private final PasswordEncoder passwords;
    private final TokenService tokens;
    private final RefreshTokenService refreshTokens;
    private final String dummyHash;

    AuthService(UserApi users, PasswordEncoder passwords, TokenService tokens, RefreshTokenService refreshTokens) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.refreshTokens = refreshTokens;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    /**
     * Создаёт пользователя и первую пару токенов в одной транзакции.
     *
     * @throws ResponseStatusException с кодом 409, если адрес уже занят
     */
    @Transactional
    public TokensDto register(String email, String password) {
        UUID id = users.createIfAbsent(email, passwords.encode(password))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT));
        return issuePair(id);
    }

    /**
     * Выдаёт токены только активному пользователю с верным паролем.
     * Для неизвестного адреса проверяет пароль по фиктивному хешу, чтобы сократить разницу во времени ответа.
     */
    public TokensDto login(String email, String password) {
        var account = users.findCredentials(email);
        boolean matches = passwords.matches(password, account.map(UserCredentials::passwordHash).orElse(dummyHash));
        if (!matches || account.isEmpty() || !account.get().active()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return issuePair(account.get().id());
    }

    /** В одной транзакции заменяет токен обновления новой парой после проверки активности пользователя. */
    @Transactional
    public TokensDto refresh(String refreshToken) {
        UUID userId = refreshTokens.consume(refreshToken);
        if (!users.isActive(userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return issuePair(userId);
    }

    /** Отзывает токен обновления. Выданный JWT остаётся действительным до истечения срока. */
    public void logout(String refreshToken) {
        refreshTokens.revoke(refreshToken);
    }

    private TokensDto issuePair(UUID userId) {
        return new TokensDto(tokens.accessToken(userId), refreshTokens.issue(userId));
    }
}
