package com.metrointelligence.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Request body for POST /api/optimization/apply matching docs/API_CONTRACTS.md.
 * Optional stateVersion provides explicit optimistic stale-preview validation.
 */
public record OptimizationApplyRequest(
        @NotNull(message = "runId is required") Long runId,
        @NotNull(message = "optimizationId is required") Long optimizationId,
        String stateVersion
) {
}
