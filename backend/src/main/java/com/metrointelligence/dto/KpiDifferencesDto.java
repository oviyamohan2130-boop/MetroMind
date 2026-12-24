package com.metrointelligence.dto;

/**
 * Projected metric deltas between baseline and optimized lookahead plans.
 */
public record KpiDifferencesDto(
        double avgWaitDeltaMin,
        double waitReductionPct,
        double maxLoadDeltaPct,
        int deniedBoardingsDelta,
        double objectiveDelta
) {
}
