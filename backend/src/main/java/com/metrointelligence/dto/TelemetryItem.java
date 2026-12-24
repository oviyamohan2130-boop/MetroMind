package com.metrointelligence.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Single train sensor telemetry payload shared with FastAPI (camelCase contract).
 */
public record TelemetryItem(
        @NotBlank(message = "trainCode is required") String trainCode,
        @NotNull(message = "motorTempC is required") Double motorTempC,
        @NotNull(message = "brakePressureBar is required") Double brakePressureBar,
        @NotNull(message = "vibrationMmS is required") Double vibrationMmS,
        @NotNull(message = "doorFaultCount is required") @Min(value = 0, message = "doorFaultCount must be >= 0") Integer doorFaultCount,
        @NotNull(message = "mileageKm is required") @Min(value = 0, message = "mileageKm must be >= 0") Double mileageKm,
        @NotNull(message = "hoursSinceMaintenance is required") @Min(value = 0, message = "hoursSinceMaintenance must be >= 0") Double hoursSinceMaintenance
) {
}
