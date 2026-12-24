package com.metrointelligence.dto;

/**
 * Disruption event payload matching docs/JSON_DATA_CONTRACTS.md.
 */
public record DisruptionDto(
        Long id,
        Long runId,
        String disruptionType,
        String severity,
        String trainCode,
        String stationCode,
        int tickStarted,
        Integer tickResolved,
        boolean isActive,
        String description
) {
}
