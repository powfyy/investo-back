package com.github.powfyy.investo.auth.internal.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.RSAKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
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
import java.util.List;

/** Настраивает хеширование паролей, ключ подписи и проверку JWT. */
@Configuration(proxyBeanMethods = false)
public class AuthConfig {

    /**
     * Проверяет подпись, издателя и срок действия JWT без допуска на расхождение часов.
     * Список {@code aud} должен содержать ровно одного получателя, указанного в настройках.
     */
    @Bean
    public JwtDecoder jwtDecoder(RSAKey key, @Value("${auth.issuer}") String issuer,
                          @Value("${auth.audience}") String audience) throws JOSEException {
        var decoder = NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build();
        var audienceValidator = new JwtClaimValidator<List<String>>("aud",
            List.of(audience)::equals);
        decoder.setJwtValidator(JwtValidators.createDefaultWithValidators(
            new JwtTimestampValidator(Duration.ZERO), new JwtIssuerValidator(issuer), audienceValidator));
        return decoder;
    }

    /** Настраивает PBKDF2 с HMAC-SHA256 и отдельной солью для каждого пароля. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new Pbkdf2PasswordEncoder("", 16, 600_000,
            Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
    }

    /** Загружает закрытый ключ RSA в формате PKCS#8 и восстанавливает из него открытый ключ. */
    @Bean
    RSAKey signingKey(@Value("${auth.private-key}") Resource pem) throws Exception {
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
