package com.metrointelligence.dto;

/**
 * Held-out test evaluation metrics returned by the Python RandomForestRegressor model.
 */
public record DemandEvaluationMetricsDto(
        double mae,
        double rmse,
        double r2Score
) {
}
