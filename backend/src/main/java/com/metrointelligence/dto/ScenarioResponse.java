package com.metrointelligence.dto;

/**
 * Response payload after changing a simulation run's scenario.
 */
public record ScenarioResponse(
        Long runId,
        String previousScenario,
        String scenario,
        int currentTick,
        String simClockTime,
        String message
) {
}
