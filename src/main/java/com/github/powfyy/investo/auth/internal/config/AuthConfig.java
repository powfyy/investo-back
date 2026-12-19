package com.github.powfyy.investo.auth.internal.config;

import com.github.powfyy.investo.auth.internal.repository.RefreshTokenRepository;
import com.github.powfyy.investo.profile.api.UserApi;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.RSAKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

/** Настраивает хеширование паролей, ключ подписи и проверку JWT. */
@Configuration(proxyBeanMethods = false)
public class AuthConfig {

    @Bean
    public JwtDecoder sessionDecoder(RSAKey key, @Value("${auth.issuer}") String issuer,
                              @Value("${auth.audience}") String audience,
                              RefreshTokenRepository sessions, UserApi users) throws JOSEException {
        var decoder = jwtDecoder(key, issuer, audience);
        return token -> {
            var jwt = decoder.decode(token);
            if (jwt.getSubject() == null || jwt.getId() == null) {
                throw new BadJwtException("Missing session");
            }
            UUID userId;
            byte[] hash;
            try {
                userId = UUID.fromString(jwt.getSubject());
                hash = Base64.getUrlDecoder().decode(jwt.getId());
            } catch (IllegalArgumentException ex) {
                throw new BadJwtException("Invalid session", ex);
            }
            if (!sessions.existsByTokenHashAndUserIdAndExpiresAtAfter(hash, userId, Instant.now())
                    || !users.isActive(userId)) {
                throw new BadJwtException("Inactive session");
            }
            return jwt;
        };
    }

    /**
     * Проверяет подпись, издателя и срок действия JWT без допуска на расхождение часов.
     * Список {@code aud} должен содержать ровно одного получателя, указанного в настройках.
     */
    public JwtDecoder jwtDecoder(RSAKey key, String issuer, String audience) throws JOSEException {
        var decoder = NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build();
        var audienceValidator = new JwtClaimValidator<List<String>>("aud",
            List.of(audience)::equals);
        decoder.setJwtValidator(JwtValidators.createDefaultWithValidators(
            new JwtTimestampValidator(Duration.ZERO), new JwtIssuerValidator(issuer), audienceValidator));
        return decoder;
    }

    /** Настраивает PBKDF2 с HMAC-SHA256 и отдельной солью для каждого пароля. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new Pbkdf2PasswordEncoder("", 16, 600_000,
            Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
    }

    /** Загружает закрытый ключ RSA в формате PKCS#8 и восстанавливает из него открытый ключ. */
    @Bean
    public RSAKey signingKey(@Value("${auth.private-key}") Resource pem) throws Exception {
        try (var input = pem.getInputStream()) {
            var key = (RSAPrivateCrtKey) RsaKeyConverters.pkcs8().convert(input);
            if (key.getModulus().bitLength() < 2048) {
                throw new IllegalArgumentException("RSA key must be at least 2048 bits");
            }
            var spec = new RSAPublicKeySpec(key.getModulus(), key.getPublicExponent());
            var publicKey = (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(spec);
            return new RSAKey.Builder(publicKey).privateKey(key).keyIDFromThumbprint().build();
        }
    }
}
