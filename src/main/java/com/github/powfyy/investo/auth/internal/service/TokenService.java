package com.github.powfyy.investo.auth.internal.service;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Выпускает подписанные JWT для доступа к API. */
@Service
public class TokenService {

    private final NimbusJwtEncoder encoder;
    private final String issuer;
    private final String audience;
    private final Duration accessTokenTtl;

    public TokenService(RSAKey key,
                 @Value("${auth.issuer}") String issuer,
                 @Value("${auth.audience}") String audience,
                 @Value("${auth.access-token-ttl}") Duration accessTokenTtl) {
        if (accessTokenTtl.toSeconds() < 1) {
            throw new IllegalArgumentException("Token lifetimes must be at least one second");
        }
        this.accessTokenTtl = accessTokenTtl;
        this.encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
        this.issuer = issuer;
        this.audience = audience;
    }

    /** Записывает идентификатор пользователя в поле {@code sub}, а уникальный идентификатор JWT в {@code jti}. */
    public String accessToken(UUID userId, String sessionId) {
        var now = Instant.now();
        var claims = JwtClaimsSet.builder()
            .issuer(issuer)
            .audience(List.of(audience))
            .subject(userId.toString())
            .id(sessionId)
            .issuedAt(now)
            .expiresAt(now.plus(accessTokenTtl))
            .build();
        return encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }
}
