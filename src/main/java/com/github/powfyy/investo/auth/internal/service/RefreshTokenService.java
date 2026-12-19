package com.github.powfyy.investo.auth.internal.service;

import com.github.powfyy.investo.auth.internal.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

/** Управляет одноразовыми токенами обновления. В базе хранит только их хеши SHA-256. */
@Service
@Transactional
class RefreshTokenService {

    private final SecureRandom random = new SecureRandom();
    private final RefreshTokenRepository tokens;
    private final Duration ttl;

    RefreshTokenService(RefreshTokenRepository tokens, @Value("${auth.refresh-token-ttl}") Duration ttl) {
        if (ttl.toSeconds() < 1) {
            throw new IllegalArgumentException("Refresh token lifetime must be at least one second");
        }
        this.tokens = tokens;
        this.ttl = ttl;
    }

    /** Удаляет просроченные токены пользователя и выдаёт новый случайный токен. */
    String issue(UUID userId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.deleteExpired(userId);
        tokens.insert(userId, hash(token), ttl.toMillis());
        return token;
    }

    /**
     * Удаляет действующий токен и возвращает идентификатор владельца.
     *
     * @throws ResponseStatusException с кодом 401, если токен отсутствует или просрочен
     */
    UUID consume(String token) {
        return tokens.consume(hash(token))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    /** Удаляет токен, если он ещё существует. Повторный отзыв допустим. */
    void revoke(String token) {
        tokens.revoke(hash(token));
    }

    private static byte[] hash(String token) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
