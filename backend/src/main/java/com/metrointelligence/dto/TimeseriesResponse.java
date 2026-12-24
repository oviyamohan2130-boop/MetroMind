package com.metrointelligence.dto;

import java.util.List;

/**
 * Response body for GET /api/analytics/timeseries matching docs/API_CONTRACTS.md.
 */
public record TimeseriesResponse(
        Long runId,
        List<TimeseriesPointDto> points
) {
}
