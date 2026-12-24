package com.metrointelligence.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Request body for POST /api/maintenance/failure-batch.
 * Matches docs/API_CONTRACTS.md (runId, optional trainCodes) and also accepts
 * optional tick + items telemetry until the train_telemetry DB repository is added in Hour 2-6.
 */
public record MaintenanceFailureBatchRequest(
        @NotNull(message = "runId is required") Long runId,
        Integer tick,
        List<String> trainCodes,
        List<@Valid TelemetryItem> items
) {
}
