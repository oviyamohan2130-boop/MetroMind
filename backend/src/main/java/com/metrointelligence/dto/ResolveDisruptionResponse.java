package com.metrointelligence.dto;

/**
 * Response body for POST /api/disruptions/{id}/resolve matching docs/API_CONTRACTS.md.
 */
public record ResolveDisruptionResponse(
        Long id,
        Long runId,
        boolean isActive,
        int tickStarted,
        Integer tickResolved,
        String restoredTrainCode,
        String message
) {
}
