package com.metrointelligence.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for switching simulation scenario (NORMAL, PEAK_HOUR, BREAKDOWN).
 */
public record ScenarioRequest(
        @NotBlank(message = "scenario is required") String scenario
) {
}
