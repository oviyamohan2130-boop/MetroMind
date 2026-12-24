package com.metrointelligence.dto;

import java.util.List;
import java.util.Map;

/**
 * Response for POST /api/optimization/apply containing actual operating changes
 * and actual persisted before/after snapshots (not 30-minute preview projections).
 */
public record OptimizationApplyResponse(
        Long optimizationId,
        Long runId,
        String lineCode,
        String status,
        double appliedHeadwayMin,
        Map<String, Double> appliedHeadways,
        List<String> deployedStandbyTrains,
        int standbyTrainsDeployed,
        int appliedAtTick,
        KpiSnapshotDto beforeKpis,
        KpiSnapshotDto afterKpis,
        String metricBasis,
        String appliedAt,
        String message
) {
}
