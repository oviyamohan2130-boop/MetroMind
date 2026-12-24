package com.metrointelligence.dto;

import java.util.List;

/**
 * Response body for GET /api/alerts matching docs/API_CONTRACTS.md.
 */
public record AlertsResponse(
        Long runId,
        int count,
        List<AlertDto> alerts
) {
}
