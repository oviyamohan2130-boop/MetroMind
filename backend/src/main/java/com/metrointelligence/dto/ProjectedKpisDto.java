package com.metrointelligence.dto;

/**
 * Projected 30-minute lookahead KPI metrics computed strictly inside preview simulation.
 * Distinct from actual persisted simulation snapshots.
 */
public record ProjectedKpisDto(
        String metricType,
        double avgWaitMin,
        double avgLoadPct,
        double maxLoadPct,
        double overcrowdingPenalty,
        int deniedBoardings,
        int finalWaitingPassengers,
        double objectiveScore
) {
}
