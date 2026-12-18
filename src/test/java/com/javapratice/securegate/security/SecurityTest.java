package com.javapratice.securegate.security;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.javapratice.securegate.risk.RiskController;
import com.javapratice.securegate.risk.RiskService;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.JwtEncoder;

@WebMvcTest(RiskController.class)
@Import({SecurityConfig.class, TestUsers.class})
class SecurityTest {

    private static final String BODY =
            "{\"accountId\":\"acc-1\",\"amount\":5000,\"newDevice\":false,"
                    + "\"newRecipient\":false,\"hour\":14}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private RiskService riskService;

    @MockitoBean
    private RateLimiter rateLimiter;   // fake: says "not limited" unless a test says otherwise

    @Autowired
    private JwtEncoder jwtEncoder;

    private String basic(String user, String password) {
        return "Basic " + Base64.getEncoder().encodeToString((user + ":" + password).getBytes());
    }

    private String service()  { return basic("service", "service-pw"); }
    private String analyst()  { return basic("analyst", "analyst-pw"); }
    private String admin()    { return basic("admin", "admin-pw"); }

    // ---------- POST /api/risk/check: SERVICE and ADMIN only ----------

    @Test
    void checkWithoutLoginIsRejected() throws Exception {
        mvc.perform(post("/api/risk/check").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void checkWithWrongPasswordIsRejected() throws Exception {
        mvc.perform(post("/api/risk/check").header("Authorization", basic("service", "wrong"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void serviceCanSubmitChecks() throws Exception {
        mvc.perform(post("/api/risk/check").header("Authorization", service())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanSubmitChecks() throws Exception {
        mvc.perform(post("/api/risk/check").header("Authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());
    }

    @Test
    void analystCannotSubmitChecks() throws Exception {
        mvc.perform(post("/api/risk/check").header("Authorization", analyst())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
    }

    // ---------- GET /api/risk/history: ANALYST and ADMIN only ----------

    @Test
    void historyWithoutLoginIsRejected() throws Exception {
        mvc.perform(get("/api/risk/history")).andExpect(status().isUnauthorized());
    }

    @Test
    void analystCanReadHistory() throws Exception {
        mvc.perform(get("/api/risk/history").header("Authorization", analyst()))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanReadHistory() throws Exception {
        mvc.perform(get("/api/risk/history").header("Authorization", admin()))
                .andExpect(status().isOk());
    }

    @Test
    void serviceCannotReadHistory() throws Exception {
        mvc.perform(get("/api/risk/history").header("Authorization", service()))
                .andExpect(status().isForbidden());
    }

    // ---------- GET /api/risk/stats: ANALYST and ADMIN only ----------

    @Test
    void statsWithoutLoginIsRejected() throws Exception {
        mvc.perform(get("/api/risk/stats")).andExpect(status().isUnauthorized());
    }

    @Test
    void analystCanReadStats() throws Exception {
        mvc.perform(get("/api/risk/stats").header("Authorization", analyst()))
                .andExpect(status().isOk());
    }

    @Test
    void serviceCannotReadStats() throws Exception {
        mvc.perform(get("/api/risk/stats").header("Authorization", service()))
                .andExpect(status().isForbidden());
    }

    // ---------- Everything else is closed ----------

    @Test
    void metricsNeedLoginAndAdminRole() throws Exception {
        mvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/metrics").header("Authorization", analyst()))
                .andExpect(status().isForbidden());
    }

    @Test
    void pathsNobodyListedAreClosedEvenForAdmin() throws Exception {
        mvc.perform(get("/api/not-a-real-endpoint").header("Authorization", admin()))
                .andExpect(status().isForbidden());
    }

    // ---------- Rate limiting ----------

    @Test
    void callsOverTheLimitGet429WithRetryAfter() throws Exception {
        when(rateLimiter.tooManyRequests("service")).thenReturn(true);
        mvc.perform(post("/api/risk/check").header("Authorization", service())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "60"));
    }

    @Test
    void theLimitIsPerUser() throws Exception {
        when(rateLimiter.tooManyRequests("service")).thenReturn(true);
        mvc.perform(get("/api/risk/history").header("Authorization", analyst()))
                .andExpect(status().isOk());   // the analyst has their own count
    }

    @Test
    void notLoggedInIsStill401EvenIfTheLimiterWouldRefuse() throws Exception {
        when(rateLimiter.tooManyRequests(anyString())).thenReturn(true);
        mvc.perform(get("/api/risk/history")).andExpect(status().isUnauthorized());
    }

    // ---- Bearer tokens ----

    @Test
    void validAnalystTokenCanReadHistory() throws Exception {
        String token = TestTokens.token(jwtEncoder, "analyst", "ANALYST", Duration.ofMinutes(5));
        mvc.perform(get("/api/risk/history").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void analystTokenCannotSubmitChecks() throws Exception {
        String token = TestTokens.token(jwtEncoder, "analyst", "ANALYST", Duration.ofMinutes(5));
        mvc.perform(post("/api/risk/check")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"accountId\":\"t1\",\"amount\":5000,\"newDevice\":false,\"newRecipient\":false,\"hour\":14}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        String token = TestTokens.token(jwtEncoder, "analyst", "ANALYST", Duration.ofMinutes(-5));
        mvc.perform(get("/api/risk/history").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void garbageTokenIsRejected() throws Exception {
        mvc.perform(get("/api/risk/history").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() throws Exception {
        // Same shape as a real token, but signed by someone who does not know our secret.
        String forged = "eyJhbGciOiJIUzI1NiJ9.eyJpc3MiOiJzZWN1cmVnYXRlIiwic3ViIjoiYWRtaW4iLCJyb2xlcyI6WyJBRE1JTiJdfQ.AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";
        mvc.perform(get("/api/risk/history").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized());
    }
}