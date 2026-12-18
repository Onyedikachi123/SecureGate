package com.javapratice.securegate.security;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

    public record Token(String accessToken, String tokenType, long expiresInSeconds) {}

    private final JwtEncoder encoder;
    private final Duration expiry;

    public TokenService(JwtEncoder encoder,
                        @Value("${securegate.jwt.expiry:15m}") Duration expiry) {
        this.encoder = encoder;
        this.expiry = expiry;
    }

    public Token issue(Authentication authentication) {
        Instant now = Instant.now();
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("securegate")
                .subject(authentication.getName())
                .issuedAt(now)
                .expiresAt(now.plus(expiry))
                .claim("roles", roles)
                .build();

        String value = encoder.encode(
                        JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new Token(value, "Bearer", expiry.toSeconds());
    }
}