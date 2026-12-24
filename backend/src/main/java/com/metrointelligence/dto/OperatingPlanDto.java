package com.metrointelligence.dto;

/**
 * Operating plan summary used inside optimization preview responses.
 */
public record OperatingPlanDto(
        String lineCode,
        double headwayMin,
        int activeHealthyTrains,
        int standbyTrains,
        double blueHeadwayMin,
        double redHeadwayMin
) {
}
