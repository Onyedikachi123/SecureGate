package com.javapratice.securegate.alerts;

import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.javapratice.securegate.alerts.AlertService.AlertItem;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private static final Set<String> STATUSES = Set.of("OPEN", "CLOSED", "ALL");

    private final AlertService alerts;

    public AlertController(AlertService alerts) {
        this.alerts = alerts;
    }

    @GetMapping
    public List<AlertItem> list(@RequestParam(defaultValue = "OPEN") String status,
                                @RequestParam(defaultValue = "50") int limit) {
        String wanted = status.toUpperCase();
        if (!STATUSES.contains(wanted)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "status must be OPEN, CLOSED or ALL");
        }
        return alerts.list(wanted, limit);
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<Void> close(@PathVariable long id, Authentication authentication) {
        return switch (alerts.close(id, authentication.getName())) {
            case CLOSED -> ResponseEntity.noContent().build();
            case NOT_FOUND -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such alert");
            case ALREADY_CLOSED -> throw new ResponseStatusException(HttpStatus.CONFLICT, "Alert is already closed");
        };
    }
}