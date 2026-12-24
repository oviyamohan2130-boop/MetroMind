package com.metrointelligence.dto;

/**
 * Static metro line metadata matching docs/API_CONTRACTS.md (GET /api/network).
 */
public record MetroLineDto(
        Long id,
        String code,
        String name,
        String colorHex,
        double baseHeadwayMin,
        double minHeadwayMin,
        double maxHeadwayMin,
        double roundTripMin
) {
}
