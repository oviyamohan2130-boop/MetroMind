package com.metrointelligence.dto;

/**
 * Track or interchange transfer edge matching docs/API_CONTRACTS.md (GET /api/network).
 */
public record RouteConnectionDto(
        Long id,
        String lineCode,
        String fromStationCode,
        String toStationCode,
        String connectionType,
        double travelTimeMin,
        double distanceKm,
        boolean isBlocked
) {
}
