package com.metrointelligence.controller;

import com.metrointelligence.dto.TimeseriesResponse;
import com.metrointelligence.service.AnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Chronological analytics time-series endpoint backed by persisted simulation records.
 */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/timeseries")
    public ResponseEntity<TimeseriesResponse> getTimeseries(
            @RequestParam Long runId,
            @RequestParam(defaultValue = "60") int lastTicks,
            @RequestParam(required = false) Integer fromTick,
            @RequestParam(required = false) Integer toTick) {
        return ResponseEntity.ok(analyticsService.getTimeseries(runId, lastTicks, fromTick, toTick));
    }
}
