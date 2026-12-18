package com.javapratice.securegate.security;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

// Builds signed tokens for tests, with any role and any age.
public final class TestTokens {

    private TestTokens() {}

    public static String token(JwtEncoder encoder, String user, String role, Duration validFor) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("securegate")
                .subject(user)
                .issuedAt(now.minusSeconds(3600))      // issued an hour ago, so a negative validFor is clearly expired
                .expiresAt(now.plus(validFor))
                .claim("roles", List.of(role))
                .build();
        return encoder.encode(
                        JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}