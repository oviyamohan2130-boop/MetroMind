package com.metrointelligence.dto;

import java.util.List;

/**
 * Consistent failure prediction batch response shared by FastAPI and Spring Boot JAVA_FALLBACK.
 */
public record FailureBatchResponse(
        String modelSource,
        String modelVersion,
        List<TrainPrediction> predictions
) {
}
