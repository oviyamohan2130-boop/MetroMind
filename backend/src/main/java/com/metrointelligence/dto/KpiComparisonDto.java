package com.metrointelligence.dto;

/**
 * Legacy-compatible KPI comparison nested in preview responses (matching OptimizationPanel.jsx).
 */
public record KpiComparisonDto(
        double beforeAvgWaitMin,
        double afterAvgWaitMin,
        double waitReductionPct,
        double beforeMaxLoadPct,
        double afterMaxLoadPct,
        int beforeDeniedBoardings,
        int afterDeniedBoardings
) {
}
