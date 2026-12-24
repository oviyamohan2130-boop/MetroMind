package com.metrointelligence.dto;

import java.util.List;

/**
 * Per-train failure risk prediction matching docs/ML_INTEGRATION.md and ai-service/schemas.py.
 * Note: When modelSource is JAVA_FALLBACK, failureProbability is a demo heuristic estimate,
 * not a real-world failure statistic.
 */
public record TrainPrediction(
        String trainCode,
        double failureProbability,
        RiskLevel riskLevel,
        List<String> topFactors
) {
}
