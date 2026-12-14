package com.javapratice.securegate;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RiskController {

    private final RiskService riskService;

    public RiskController(RiskService riskService) {
        this.riskService = riskService;
    }

    @PostMapping("/api/risk/check")
    public RiskService.Result check(@Valid @RequestBody RiskService.Request request) {
        return riskService.check(request);
    }
}