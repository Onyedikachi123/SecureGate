package com.javapratice.securegate.risk;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class RiskController {

    private final RiskService riskService;

    public RiskController(RiskService riskService) {
        this.riskService = riskService;
    }

    @PostMapping("/api/risk/check")
    public RiskService.Result check(@Valid @RequestBody RiskService.Request request,
                                    Authentication authentication) {
        return riskService.check(request, authentication.getName());
    }

    @GetMapping("/api/risk/history")
    public List<RiskService.HistoryItem> history(@RequestParam(defaultValue = "20") int limit) {
        return riskService.history(limit);
    }

    @GetMapping("/api/risk/stats")
    public RiskService.Stats stats() {
        return riskService.stats();
    }
}