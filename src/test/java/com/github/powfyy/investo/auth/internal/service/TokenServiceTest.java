package com.github.powfyy.investo.auth.internal.service;

import com.github.powfyy.investo.auth.internal.config.AuthConfig;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class TokenServiceTest {

    @Test
    public void acceptsOnlyTokensForConfiguredIssuerAndAudience() throws Exception {
        var key = new RSAKeyGenerator(2048).keyIDFromThumbprint(true).generate();
        var issuer = "https://issuer.example";
        var decoder = new AuthConfig().jwtDecoder(key, issuer, "investo");
        var user = UUID.randomUUID();
        var accessTtl = Duration.ofMinutes(20);
        var tokens = new TokenService(key, issuer, "investo", accessTtl);
        assertThrows(IllegalArgumentException.class,
            () -> new TokenService(key, issuer, "investo", Duration.ZERO));
        var jwt = tokens.accessToken(user, "session");
        var access = decoder.decode(jwt);
        assertEquals(accessTtl, Duration.between(access.getIssuedAt(), access.getExpiresAt()));
        assertEquals(user.toString(), access.getSubject());

        var wrongAudience = new TokenService(key, issuer, "other", accessTtl).accessToken(user, "session");
        var wrongIssuer = new TokenService(key, "https://other.example", "investo", accessTtl).accessToken(user, "session");
        assertThrows(JwtException.class, () -> decoder.decode(wrongAudience));
        assertThrows(JwtException.class, () -> decoder.decode(wrongIssuer));
    }
}
