package com.metrointelligence.dto;

import java.util.List;

/**
 * Complete before/after KPI comparison response strictly separating actual persisted
 * simulation measurements from the original 30-minute preview projection.
 */
public record ActualKpiComparisonResponse(
        Long optimizationId,
        Long runId,
        String lineCode,
        String comparisonStatus,
        String metricType,
        int beforeTick,
        Integer afterTick,
        Integer ticksElapsed,
        KpiSnapshotDto actualBeforeKpis,
        KpiSnapshotDto actualAfterKpis,
        List<KpiMetricDeltaDto> metricDeltas,
        ProjectedComparisonSummary projectedComparison,
        String message
) {
    /**
     * Original 30-minute lookahead projection captured during POST /api/optimization/preview.
     * Clearly distinguished from actual simulation measurements.
     */
    public record ProjectedComparisonSummary(
            String metricType,
            double beforeAvgWaitMin,
            double afterAvgWaitMin,
            double beforeMaxLoadPct,
            double afterMaxLoadPct,
            int beforeDeniedBoardings,
            int afterDeniedBoardings,
            double costScoreBefore,
            double costScoreAfter
    ) {
    }
}
