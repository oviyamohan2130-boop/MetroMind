package com.metrointelligence.dto;

/**
 * Response payload for tick and advance endpoints.
 */
public record TickResponse(
        Long runId,
        int previousTick,
        int currentTick,
        int stepsExecuted,
        String simClockTime,
        String scenario,
        int newAlertsCount,
        String modelSource,
        KpiSnapshotDto kpis
) {
}
