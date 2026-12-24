package com.metrointelligence.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Request body for Spring Boot POST /api/analytics/demand-forecast.
 * Pulls actual persisted passenger flow from passenger_queues for the given run and station.
 */
public record StationDemandForecastRequest(
        @NotNull(message = "runId is required") Long runId,
        @NotBlank(message = "stationCode is required") String stationCode,
        @Min(value = 0, message = "hourOfDay must be 0..23")
        @Max(value = 23, message = "hourOfDay must be 0..23")
        Integer hourOfDay,
        @Min(value = 0, message = "dayOfWeek must be 0..6")
        @Max(value = 6, message = "dayOfWeek must be 0..6")
        Integer dayOfWeek,
        List<Integer> forecastIntervals
) {
}
