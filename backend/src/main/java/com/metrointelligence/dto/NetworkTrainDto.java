package com.metrointelligence.dto;

/**
 * Static fleet entry returned inside GET /api/network matching docs/API_CONTRACTS.md.
 */
public record NetworkTrainDto(
        Long id,
        String trainCode,
        String lineCode,
        int capacity,
        boolean isStandby,
        String defaultStatus
) {
}
