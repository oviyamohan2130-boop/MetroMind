package com.metrointelligence.dto;

/**
 * Single forecast horizon output (15, 30, or 60 simulated minutes).
 */
public record DemandIntervalForecastDto(
        int intervalMinutes,
        double predictedArrivals,
        double predictedTotalDemand
) {
}
