package com.metrointelligence.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request body for POST /api/disruptions matching docs/API_CONTRACTS.md.
 */
public record CreateDisruptionRequest(
        @NotNull(message = "runId is required") Long runId,
        @NotBlank(message = "disruptionType is required") String disruptionType,
        @NotBlank(message = "severity is required") String severity,
        String trainCode,
        String stationCode,
        @NotBlank(message = "description is required")
        @Size(max = 255, message = "description must be at most 255 characters")
        String description
) {
}
