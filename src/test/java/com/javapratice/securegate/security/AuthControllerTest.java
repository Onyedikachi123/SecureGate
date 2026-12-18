package com.javapratice.securegate.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, TestUsers.class, TokenService.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @MockitoBean
    private RateLimiter rateLimiter;

    @Test
    void goodPasswordGetsABearerToken() throws Exception {
        mvc.perform(post("/api/auth/token").with(httpBasic("analyst", "analyst-pw")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(900));
    }

    @Test
    void wrongPasswordGetsNoToken() throws Exception {
        mvc.perform(post("/api/auth/token").with(httpBasic("analyst", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void noLoginGetsNoToken() throws Exception {
        mvc.perform(post("/api/auth/token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aTokenCannotMintAnotherToken() throws Exception {
        String token = TestTokens.token(jwtEncoder, "analyst", "ANALYST", Duration.ofMinutes(5));
        mvc.perform(post("/api/auth/token").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}