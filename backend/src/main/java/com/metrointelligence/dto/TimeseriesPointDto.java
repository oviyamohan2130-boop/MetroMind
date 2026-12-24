package com.metrointelligence.dto;

/**
 * Single chronological KPI point inside GET /api/analytics/timeseries.
 * Derived strictly from persisted simulation_states and failure_predictions records.
 */
public record TimeseriesPointDto(
        int tick,
        String simClockTime,
        String scenario,
        double avgWaitTimeMin,
        double maxTrainLoadPct,
        double avgTrainLoadPct,
        double avgCrowdingPct,
        int totalWaitingPassengers,
        int deniedBoardingsTick,
        int deniedBoardingsTotal,
        int activeDisruptions,
        int highRiskTrains,
        boolean optimizationApplied,
        Double avgFailureRisk,
        Double maxFailureRisk
) {
}
