package com.metrointelligence.dto;

/**
 * Response payload for POST /api/simulation/runs, pause, and resume endpoints.
 */
public record SimulationRunResponse(
        Long runId,
        String name,
        String scenario,
        String status,
        int currentTick,
        String simClockTime,
        double blueHeadwayMin,
        double redHeadwayMin,
        String createdAt
) {
}
