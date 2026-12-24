package com.metrointelligence.dto;

import java.util.List;

/**
 * Request body sent from Spring Boot to FastAPI POST /predict/demand-forecast.
 */
public record FastApiDemandForecastRequest(
        long runId,
        String stationCode,
        String scenario,
        int currentWaitingPassengers,
        double recentArrivalRate,
        double recentBoardingRate,
        int recentDeniedBoardings,
        int hourOfDay,
        int dayOfWeek,
        Double previousDemand15m,
        List<Integer> forecastIntervals
) {
}
