package com.metrointelligence.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for POST /api/optimization/preview matching docs/API_CONTRACTS.md.
 */
public record OptimizationPreviewRequest(
        @NotNull(message = "runId is required") Long runId,
        String lineCode,
        @Min(value = 5, message = "horizonTicks must be >= 5")
        @Max(value = 60, message = "horizonTicks must be <= 60")
        Integer horizonTicks,
        @DecimalMin(value = "0.10", message = "targetLoadFactor must be > 0.10")
        @DecimalMax(value = "1.00", message = "targetLoadFactor must be <= 1.00")
        Double targetLoadFactor
) {
}
