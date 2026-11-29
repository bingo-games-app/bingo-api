package com.bingo.games.app.bingo.auth;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtTokenServiceTest {

    private static final String ISSUER = "https://bingo.games.app";
    private static final SecretKey KEY = new SecretKeySpec(new byte[32], "HmacSHA256");

    @Test
    void tokenHasRequiredClaimsAndValidSignature() {
        UUID userId = UUID.randomUUID();
        JwtTokenService.Token issued = new JwtTokenService(encoder(), 86400).issue(userId);
        var jwt = decoder().decode(issued.token());

        assertEquals(userId.toString(), jwt.getSubject());
        assertEquals(ISSUER, jwt.getIssuer().toString());
        assertEquals("access", jwt.getClaimAsString("token_use"));
        assertNotNull(jwt.getIssuedAt());
        assertNotNull(jwt.getExpiresAt());
        assertEquals(86400, issued.expiresIn());
    }

    @Test
    void rejectsTamperedAndExpiredTokens() {
        JwtTokenService.Token issued = new JwtTokenService(encoder(), 86400).issue(UUID.randomUUID());
        assertThrows(JwtException.class, () -> decoder().decode(issued.token() + "x"));

        Instant now = Instant.now();
        JwtClaimsSet expiredClaims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(UUID.randomUUID().toString())
                .issuedAt(now.minusSeconds(120))
                .expiresAt(now.minusSeconds(60))
                .claim("token_use", "access")
                .build();
        String expired = encoder().encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(), expiredClaims)).getTokenValue();

        assertThrows(JwtException.class, () -> decoder().decode(expired));
    }

    private static JwtEncoder encoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(KEY));
    }

    private static JwtDecoder decoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(KEY).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
        return decoder;
    }
}
