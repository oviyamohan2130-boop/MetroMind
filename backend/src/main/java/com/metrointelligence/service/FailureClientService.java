package com.metrointelligence.service;

import com.metrointelligence.dto.FailureBatchRequest;
import com.metrointelligence.dto.FailureBatchResponse;
import com.metrointelligence.dto.RiskLevel;
import com.metrointelligence.dto.TelemetryItem;
import com.metrointelligence.dto.TrainPrediction;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Client for the Python FastAPI predictive failure endpoint (POST /predict/failure-batch).
 *
 * <p>If FastAPI returns HTTP 503 (for example, while the Random Forest model artifact is not
 * trained yet), another HTTP error, a malformed/empty response, a connection refusal, or a read/connect
 * timeout, this service automatically activates the deterministic {@code JAVA_FALLBACK} scorer.
 *
 * <p><strong>Demo Heuristic Notice:</strong> Probabilities produced by {@code JAVA_FALLBACK} are
 * simplified, deterministic demo heuristic estimates derived from sensor thresholds documented in
 * {@code docs/ML_INTEGRATION.md}. They do <em>not</em> represent real-world metro failure statistics.
 */
@Service
public class FailureClientService {

    private static final Logger log = LoggerFactory.getLogger(FailureClientService.class);

    public static final String FASTAPI_MODEL_SOURCE = "FASTAPI_ML";
    public static final String FALLBACK_MODEL_SOURCE = "JAVA_FALLBACK";
    public static final String FALLBACK_MODEL_VERSION = "rule-v1";

    private static final double WEIGHT_TEMP = 0.30;
    private static final double WEIGHT_VIBRATION = 0.25;
    private static final double WEIGHT_BRAKE = 0.20;
    private static final double WEIGHT_DOOR_FAULTS = 0.15;
    private static final double WEIGHT_MAINTENANCE = 0.10;

    private static final double FACTOR_THRESHOLD = 0.50;
    private static final double MEDIUM_RISK_THRESHOLD = 0.40;
    private static final double HIGH_RISK_THRESHOLD = 0.70;

    private final RestClient aiServiceRestClient;

    public FailureClientService(@Qualifier("aiServiceRestClient") RestClient aiServiceRestClient) {
        this.aiServiceRestClient = aiServiceRestClient;
    }

    /**
     * Calls FastAPI POST /predict/failure-batch and falls back to deterministic demo heuristic
     * scoring when the ML service or model artifact is unavailable.
     */
    public FailureBatchResponse evaluateBatch(FailureBatchRequest request) {
        try {
            FailureBatchResponse response = aiServiceRestClient.post()
                    .uri("/predict/failure-batch")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(FailureBatchResponse.class);

            if (response != null && response.predictions() != null && !response.predictions().isEmpty()) {
                return response;
            }

            log.warn("FastAPI returned an empty failure-batch response for runId={}, tick={}. Activating {}.",
                    request.runId(), request.tick(), FALLBACK_MODEL_SOURCE);
        } catch (HttpServerErrorException.ServiceUnavailable ex) {
            log.warn("FastAPI model unavailable (HTTP 503) for runId={}, tick={}: {}. Activating {}.",
                    request.runId(), request.tick(), ex.getResponseBodyAsString(), FALLBACK_MODEL_SOURCE);
        } catch (RestClientResponseException ex) {
            log.warn("FastAPI returned HTTP {} for runId={}, tick={}: {}. Activating {}.",
                    ex.getStatusCode().value(), request.runId(), request.tick(),
                    ex.getResponseBodyAsString(), FALLBACK_MODEL_SOURCE);
        } catch (ResourceAccessException ex) {
            log.warn("FastAPI unreachable or timed out for runId={}, tick={}: {}. Activating {}.",
                    request.runId(), request.tick(), ex.getMessage(), FALLBACK_MODEL_SOURCE);
        } catch (RestClientException ex) {
            log.warn("FastAPI client error for runId={}, tick={}: {}. Activating {}.",
                    request.runId(), request.tick(), ex.getMessage(), FALLBACK_MODEL_SOURCE);
        }

        return applyDemoHeuristicFallback(request.items());
    }

    /**
     * Deterministic JAVA_FALLBACK heuristic estimator matching docs/ML_INTEGRATION.md.
     *
     * <p>DEMO HEURISTIC ONLY — not trained on real operational data and not a statistical failure rate.
     */
    public FailureBatchResponse applyDemoHeuristicFallback(List<TelemetryItem> items) {
        List<TrainPrediction> predictions = items.stream()
                .map(this::scoreTelemetryItem)
                .toList();

        return new FailureBatchResponse(
                FALLBACK_MODEL_SOURCE,
                FALLBACK_MODEL_VERSION,
                predictions
        );
    }

    private TrainPrediction scoreTelemetryItem(TelemetryItem item) {
        double tempScore = clamp((item.motorTempC() - 70.0) / 35.0, 0.0, 1.0);
        double vibScore = clamp((item.vibrationMmS() - 2.5) / 6.0, 0.0, 1.0);
        double brakeScore = clamp((6.8 - item.brakePressureBar()) / 2.5, 0.0, 1.0);
        double doorScore = clamp(item.doorFaultCount() / 5.0, 0.0, 1.0);
        double maintScore = clamp((item.hoursSinceMaintenance() - 150.0) / 300.0, 0.0, 1.0);

        double rawProbability = WEIGHT_TEMP * tempScore
                + WEIGHT_VIBRATION * vibScore
                + WEIGHT_BRAKE * brakeScore
                + WEIGHT_DOOR_FAULTS * doorScore
                + WEIGHT_MAINTENANCE * maintScore;

        double failureProbability = round4(clamp(rawProbability, 0.0, 1.0));
        RiskLevel riskLevel = classifyRisk(failureProbability);

        List<String> topFactors = new ArrayList<>();
        if (tempScore >= FACTOR_THRESHOLD) {
            topFactors.add("Elevated motor temperature");
        }
        if (vibScore >= FACTOR_THRESHOLD) {
            topFactors.add("High vibration reading");
        }
        if (brakeScore >= FACTOR_THRESHOLD) {
            topFactors.add("Low brake pressure");
        }
        if (doorScore >= FACTOR_THRESHOLD) {
            topFactors.add("Repeated door faults");
        }
        if (maintScore >= FACTOR_THRESHOLD) {
            topFactors.add("Overdue maintenance hours");
        }

        return new TrainPrediction(
                item.trainCode(),
                failureProbability,
                riskLevel,
                topFactors
        );
    }

    private static RiskLevel classifyRisk(double probability) {
        if (probability >= HIGH_RISK_THRESHOLD) {
            return RiskLevel.HIGH;
        }
        if (probability >= MEDIUM_RISK_THRESHOLD) {
            return RiskLevel.MEDIUM;
        }
        return RiskLevel.LOW;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double round4(double value) {
        return BigDecimal.valueOf(value)
                .setScale(4, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
