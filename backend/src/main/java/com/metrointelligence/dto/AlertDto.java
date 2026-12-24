package com.metrointelligence.dto;

/**
 * Alert payload matching docs/API_CONTRACTS.md.
 */
public record AlertDto(
        Long id,
        Long runId,
        int tick,
        String alertType,
        String severity,
        String entityType,
        String entityRef,
        String message,
        boolean acknowledged,
        String createdAt
) {
}
