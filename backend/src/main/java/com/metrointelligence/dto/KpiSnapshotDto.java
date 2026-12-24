package com.metrointelligence.dto;

/**
 * Aggregate per-tick KPI snapshot matching docs/API_CONTRACTS.md and docs/JSON_DATA_CONTRACTS.md.
 */
public record KpiSnapshotDto(
        double avgWaitTimeMin,
        double maxTrainLoadPct,
        double avgTrainLoadPct,
        double avgCrowdingPct,
        int totalWaitingPassengers,
        int deniedBoardingsTick,
        int deniedBoardingsTotal,
        int activeDisruptions,
        int highRiskTrains
) {
}
