package com.metrointelligence.controller;

import com.metrointelligence.dto.DemandForecastApiResponse;
import com.metrointelligence.dto.StationDemandForecastRequest;
import com.metrointelligence.service.DemandForecastService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes 15/30/60-minute passenger demand forecasts backed by persisted station
 * flow history and Python RandomForestRegressor (with deterministic JAVA_FALLBACK).
 */
@RestController
@RequestMapping("/api/analytics")
public class DemandForecastController {

    private final DemandForecastService demandForecastService;

    public DemandForecastController(DemandForecastService demandForecastService) {
        this.demandForecastService = demandForecastService;
    }

    @PostMapping("/demand-forecast")
    public ResponseEntity<DemandForecastApiResponse> forecast(
            @Valid @RequestBody StationDemandForecastRequest request) {
        return ResponseEntity.ok(demandForecastService.forecastForStation(request));
    }

    @GetMapping("/demand-forecast")
    public ResponseEntity<DemandForecastApiResponse> forecastGet(
            @RequestParam Long runId,
            @RequestParam String stationCode,
            @RequestParam(required = false) Integer hourOfDay,
            @RequestParam(required = false) Integer dayOfWeek,
            @RequestParam(required = false) List<Integer> forecastIntervals) {
        StationDemandForecastRequest request = new StationDemandForecastRequest(
                runId, stationCode, hourOfDay, dayOfWeek, forecastIntervals);
        return ResponseEntity.ok(demandForecastService.forecastForStation(request));
    }
}
