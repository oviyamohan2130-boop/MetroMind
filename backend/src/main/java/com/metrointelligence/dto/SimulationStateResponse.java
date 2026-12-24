package com.metrointelligence.dto;

import java.util.List;

/**
 * Full simulation state response matching GET /api/simulation/{runId}/state
 * and GET /api/simulation/runs/{runId}/state.
 */
public record SimulationStateResponse(
        Long runId,
        String name,
        String scenario,
        String status,
        int currentTick,
        String simClockTime,
        double blueHeadwayMin,
        double redHeadwayMin,
        KpiSnapshotDto kpis,
        List<PassengerQueueDto> passengerQueues,
        List<TrainStateDto> trains,
        List<DisruptionDto> activeDisruptions,
        List<AlertDto> recentAlerts
) {
}
