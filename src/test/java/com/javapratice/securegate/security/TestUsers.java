package com.javapratice.securegate.security;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

// Fake logins (service-pw, analyst-pw, admin-pw) and a token key, for the web tests.
@TestConfiguration
public class TestUsers {

    private static final SecretKey KEY = new SecretKeySpec(
            "test-secret-test-secret-test-secret!!".getBytes(StandardCharsets.UTF_8), "HmacSHA256");

    @Bean
    UserDetailsService testUsers(PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
                User.withUsername("service").password(encoder.encode("service-pw")).roles("SERVICE").build(),
                User.withUsername("analyst").password(encoder.encode("analyst-pw")).roles("ANALYST").build(),
                User.withUsername("admin").password(encoder.encode("admin-pw")).roles("ADMIN").build());
    }

    @Bean
    JwtDecoder testJwtDecoder() {
        return NimbusJwtDecoder.withSecretKey(KEY).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    JwtEncoder testJwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(KEY));
    }
}