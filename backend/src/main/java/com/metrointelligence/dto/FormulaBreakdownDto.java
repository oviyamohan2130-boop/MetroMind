package com.metrointelligence.dto;

/**
 * Explicit mathematical inputs and constraint bounds used by the deterministic optimizer.
 */
public record FormulaBreakdownDto(
        double peakArrivalRatePerMin,
        int trainCapacity,
        double targetLoadFactor,
        double capacityHeadwayMin,
        double fleetMinHeadwayMin,
        double minHeadwayMin,
        double maxHeadwayMin,
        double headwayIncrementMin,
        int healthyActiveTrains,
        int standbyAvailable,
        double roundTripMin,
        int horizonTicks,
        double weightWait,
        double weightCrowd,
        double weightDenied,
        double weightStandby
) {
}
