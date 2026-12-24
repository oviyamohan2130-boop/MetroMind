package com.metrointelligence.service;

import com.metrointelligence.dto.DemandIntervalForecastDto;
import com.metrointelligence.dto.FastApiDemandForecastRequest;
import com.metrointelligence.dto.FastApiDemandForecastResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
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
 * Client for Python FastAPI POST /predict/demand-forecast.
 * Reuses the existing {@code aiServiceRestClient} bean configured with
 * {@code metro.ai-service.base-url} (http://localhost:8000) and a 2-second timeout.
 *
 * <p>Falls back deterministically to {@code JAVA_FALLBACK} when FastAPI is unavailable
 * or returns HTTP 503/errors. Never claims fallback outputs came from ML.
 */
@Service
public class DemandForecastClientService {

    private static final Logger log = LoggerFactory.getLogger(DemandForecastClientService.class);

    public static final String PYTHON_ML_SOURCE = "PYTHON_ML";
    public static final String FALLBACK_SOURCE = "JAVA_FALLBACK";
    public static final String FALLBACK_VERSION = "demand-rule-v1";

    private final RestClient aiServiceRestClient;

    public DemandForecastClientService(@Qualifier("aiServiceRestClient") RestClient aiServiceRestClient) {
        this.aiServiceRestClient = aiServiceRestClient;
    }

    public FastApiDemandForecastResponse forecast(FastApiDemandForecastRequest request, double stationBaseRate) {
        try {
            FastApiDemandForecastResponse response = aiServiceRestClient.post()
                    .uri("/predict/demand-forecast")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(FastApiDemandForecastResponse.class);

            if (response != null && response.forecasts() != null && !response.forecasts().isEmpty()) {
                return response;
            }

            log.warn("FastAPI returned empty demand forecast for station={}. Activating {}.",
                    request.stationCode(), FALLBACK_SOURCE);
        } catch (HttpServerErrorException.ServiceUnavailable ex) {
            log.warn("FastAPI demand model unavailable (HTTP 503) for station={}: {}. Activating {}.",
                    request.stationCode(), ex.getResponseBodyAsString(), FALLBACK_SOURCE);
        } catch (RestClientResponseException ex) {
            log.warn("FastAPI demand forecast returned HTTP {} for station={}. Activating {}.",
                    ex.getStatusCode().value(), request.stationCode(), FALLBACK_SOURCE);
        } catch (ResourceAccessException ex) {
            log.warn("FastAPI unreachable or timed out for demand forecast station={}: {}. Activating {}.",
                    request.stationCode(), ex.getMessage(), FALLBACK_SOURCE);
        } catch (RestClientException ex) {
            log.warn("FastAPI demand client error for station={}: {}. Activating {}.",
                    request.stationCode(), ex.getMessage(), FALLBACK_SOURCE);
        }

        return deterministicFallback(request, stationBaseRate);
    }

    /**
     * Deterministic Java fallback formula (demo heuristic, not ML).
     */
    public FastApiDemandForecastResponse deterministicFallback(
            FastApiDemandForecastRequest request, double stationBaseRate) {
        double scenarioMult = switch (request.scenario()) {
            case "PEAK_HOUR" -> 2.2;
            case "BREAKDOWN" -> 1.3;
            default -> 1.0;
        };
        double hourMult = (request.hourOfDay() >= 7 && request.hourOfDay() <= 10)
                || (request.hourOfDay() >= 17 && request.hourOfDay() <= 20)
                ? 1.25
                : (request.hourOfDay() >= 11 && request.hourOfDay() <= 16 ? 0.95 : 0.65);
        double weekendMult = request.dayOfWeek() >= 5 ? 0.78 : 1.0;

        double observedRate = request.recentArrivalRate() > 0.0
                ? request.recentArrivalRate()
                : Math.max(1.0, stationBaseRate * scenarioMult);
        double blendedRate = Math.max(0.0, 0.70 * observedRate + 0.30 * (stationBaseRate * scenarioMult * hourMult * weekendMult));

        List<DemandIntervalForecastDto> forecasts = request.forecastIntervals().stream()
                .map(interval -> {
                    double horizonDecay = interval == 15 ? 1.0 : (interval == 30 ? 0.97 : 0.92);
                    double predictedArrivals = round2(Math.max(0.0, blendedRate * interval * horizonDecay));
                    double totalDemand = round2(request.currentWaitingPassengers() + predictedArrivals);
                    return new DemandIntervalForecastDto(interval, predictedArrivals, totalDemand);
                })
                .toList();

        return new FastApiDemandForecastResponse(
                request.stationCode(),
                request.scenario(),
                FALLBACK_SOURCE,
                FALLBACK_VERSION,
                null,
                forecasts
        );
    }

    private static double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
