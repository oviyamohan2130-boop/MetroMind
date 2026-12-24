package com.metrointelligence.dto;

/**
 * Per-train live position, load, and failure risk snapshot matching docs/API_CONTRACTS.md.
 */
public record TrainStateDto(
        Long trainId,
        String trainCode,
        String lineCode,
        String status,
        boolean isStandby,
        String currentStationCode,
        String nextStationCode,
        String direction,
        double progressPct,
        int onboardPassengers,
        int capacity,
        double loadFactorPct,
        double delayMin,
        Double failureProbability,
        String riskLevel
) {
}
