package com.metrointelligence.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Optional request body for tick/advance endpoints (defaults to 1 step).
 */
public record TickRequest(
        @Min(value = 1, message = "steps must be >= 1")
        @Max(value = 60, message = "steps must be <= 60")
        Integer steps
) {
}
