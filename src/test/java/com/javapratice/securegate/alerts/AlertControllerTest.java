package com.javapratice.securegate.alerts;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.javapratice.securegate.alerts.AlertService.CloseResult;
import com.javapratice.securegate.security.RateLimiter;
import com.javapratice.securegate.security.SecurityConfig;

@WebMvcTest(value = AlertController.class, properties = {
        "securegate.users.service-password=service-pw",
        "securegate.users.analyst-password=analyst-pw",
        "securegate.users.admin-password=admin-pw"
})
@Import(SecurityConfig.class)
class AlertControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AlertService alertService;

    @MockitoBean
    private RateLimiter rateLimiter;

    private String basic(String user, String password) {
        return "Basic " + Base64.getEncoder().encodeToString((user + ":" + password).getBytes());
    }

    private String service() { return basic("service", "service-pw"); }
    private String analyst() { return basic("analyst", "analyst-pw"); }
    private String admin()   { return basic("admin", "admin-pw"); }

    @Test
    void listWithoutLoginIsRejected() throws Exception {
        mvc.perform(get("/api/alerts")).andExpect(status().isUnauthorized());
    }

    @Test
    void serviceCannotListAlerts() throws Exception {
        mvc.perform(get("/api/alerts").header("Authorization", service()))
                .andExpect(status().isForbidden());
    }

    @Test
    void analystCanListAlerts() throws Exception {
        mvc.perform(get("/api/alerts").header("Authorization", analyst()))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanListAlerts() throws Exception {
        mvc.perform(get("/api/alerts").header("Authorization", admin()))
                .andExpect(status().isOk());
    }

    @Test
    void anUnknownStatusIsABadRequest() throws Exception {
        mvc.perform(get("/api/alerts?status=NONSENSE").header("Authorization", analyst()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void analystCanCloseAnAlert() throws Exception {
        when(alertService.close(eq(1L), eq("analyst"))).thenReturn(CloseResult.CLOSED);
        mvc.perform(post("/api/alerts/1/close").header("Authorization", analyst()))
                .andExpect(status().isNoContent());
    }

    @Test
    void serviceCannotCloseAnAlert() throws Exception {
        mvc.perform(post("/api/alerts/1/close").header("Authorization", service()))
                .andExpect(status().isForbidden());
    }

    @Test
    void closingAMissingAlertIs404() throws Exception {
        when(alertService.close(eq(99L), eq("analyst"))).thenReturn(CloseResult.NOT_FOUND);
        mvc.perform(post("/api/alerts/99/close").header("Authorization", analyst()))
                .andExpect(status().isNotFound());
    }

    @Test
    void closingAnAlreadyClosedAlertIs409() throws Exception {
        when(alertService.close(eq(2L), eq("analyst"))).thenReturn(CloseResult.ALREADY_CLOSED);
        mvc.perform(post("/api/alerts/2/close").header("Authorization", analyst()))
                .andExpect(status().isConflict());
    }
}