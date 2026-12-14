package com.javapratice.securegate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(value = RiskController.class, properties = "securegate.api.password=test-password")
@Import(SecurityConfig.class)
class SecurityTest {

    private static final String BODY =
            "{\"amount\":5000,\"newDevice\":false,\"newRecipient\":false,\"hour\":14}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private RiskService riskService;

    private String basic(String password) {
        return "Basic " + Base64.getEncoder().encodeToString(("kachi:" + password).getBytes());
    }

    @Test
    void noPasswordIsRejected() throws Exception {
        mvc.perform(post("/api/risk/check").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(post("/api/risk/check").header("Authorization", basic("wrong"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rightPasswordIsAccepted() throws Exception {
        mvc.perform(post("/api/risk/check").header("Authorization", basic("test-password"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());
    }

    @Test
    void historyWithoutPasswordIsRejected() throws Exception {
        mvc.perform(get("/api/risk/history")).andExpect(status().isUnauthorized());
    }

    @Test
    void historyWithPasswordIsAccepted() throws Exception {
        mvc.perform(get("/api/risk/history").header("Authorization", basic("test-password")))
                .andExpect(status().isOk());
    }

    @Test
    void statsWithoutPasswordIsRejected() throws Exception {
        mvc.perform(get("/api/risk/stats")).andExpect(status().isUnauthorized());
    }
}