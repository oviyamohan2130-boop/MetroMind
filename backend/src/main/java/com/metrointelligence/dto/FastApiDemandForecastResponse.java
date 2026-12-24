package com.metrointelligence.dto;

import java.util.List;

/**
 * Response body received from FastAPI POST /predict/demand-forecast.
 */
public record FastApiDemandForecastResponse(
        String stationCode,
        String scenario,
        String modelSource,
        String modelVersion,
        DemandEvaluationMetricsDto evaluationMetrics,
        List<DemandIntervalForecastDto> forecasts
) {
}
