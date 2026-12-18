package com.javapratice.securegate.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final TokenService tokens;

    public AuthController(TokenService tokens) {
        this.tokens = tokens;
    }

    @PostMapping("/token")
    public TokenService.Token token(Authentication authentication) {
        // A token cannot mint a new token, or a stolen one would never expire.
        if (authentication instanceof JwtAuthenticationToken) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Log in with your username and password to get a new token");
        }
        return tokens.issue(authentication);
    }
}