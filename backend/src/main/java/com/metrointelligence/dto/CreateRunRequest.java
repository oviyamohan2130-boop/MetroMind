package com.metrointelligence.dto;

import jakarta.validation.constraints.Size;

/**
 * Request payload for POST /api/simulation/runs.
 */
public record CreateRunRequest(
        @Size(max = 100, message = "name must be at most 100 characters") String name,
        String scenario,
        String simStartTime
) {
}
