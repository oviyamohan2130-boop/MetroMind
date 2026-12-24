package com.metrointelligence.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Request body sent from Spring Boot to FastAPI POST /predict/failure-batch.
 */
public record FailureBatchRequest(
        @NotNull(message = "runId is required") Long runId,
        @NotNull(message = "tick is required") Integer tick,
        @NotEmpty(message = "items must not be empty") List<@Valid TelemetryItem> items
) {
}
