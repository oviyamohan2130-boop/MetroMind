package com.metrointelligence.dto;

import java.util.List;

/**
 * Public API response for Spring Boot demand forecast endpoints.
 * Keeps forecast predictions strictly separate from actual observed passenger counts.
 */
public record DemandForecastApiResponse(
        Long runId,
        int tick,
        String stationCode,
        String stationName,
        String scenario,
        int currentWaitingPassengers,
        double observedRecentArrivalRate,
        String forecastType,
        String modelSource,
        String modelVersion,
        DemandEvaluationMetricsDto evaluationMetrics,
        List<DemandIntervalForecastDto> forecasts
) {
}
