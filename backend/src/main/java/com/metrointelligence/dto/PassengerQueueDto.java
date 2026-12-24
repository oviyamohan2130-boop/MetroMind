package com.metrointelligence.dto;

/**
 * Per-station passenger queue snapshot matching docs/JSON_DATA_CONTRACTS.md.
 */
public record PassengerQueueDto(
        Long stationId,
        String stationCode,
        String stationName,
        String lineCode,
        int waitingPassengers,
        int platformCapacity,
        int arrivedThisTick,
        int boardedThisTick,
        int alightedThisTick,
        int deniedBoardings,
        double crowdingPct,
        double avgWaitMin
) {
}
