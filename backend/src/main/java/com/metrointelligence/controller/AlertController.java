package com.metrointelligence.controller;

import com.metrointelligence.dto.AlertsResponse;
import com.metrointelligence.service.AlertService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Persisted alert retrieval and filtering endpoint matching docs/API_CONTRACTS.md.
 */
@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public ResponseEntity<AlertsResponse> getAlerts(
            @RequestParam Long runId,
            @RequestParam(required = false) Boolean acknowledged,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String alertType) {
        return ResponseEntity.ok(alertService.getAlerts(runId, acknowledged, severity, alertType));
    }
}
