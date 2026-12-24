package com.metrointelligence.dto;

/**
 * Static station topology record matching docs/API_CONTRACTS.md and MetroSvgMap.jsx.
 */
public record StationDto(
        Long id,
        Long lineId,
        String lineCode,
        String stationCode,
        String name,
        int sequenceOrder,
        int platformCapacity,
        double baseArrivalRate,
        boolean isInterchange,
        String interchangeGroup,
        int mapX,
        int mapY
) {
}
