package com.metrointelligence.dto;

import java.util.Map;

/**
 * Full response for POST /api/optimization/preview.
 * Preserves existing OptimizationPanel.jsx fields and adds explicit baseline feasibility,
 * capacity-shortage reporting, stateVersion for stale-preview detection, candidate count,
 * and projected KPI deltas.
 */
public record OptimizationPreviewResponse(
        Long optimizationId,
        Long runId,
        String lineCode,
        int tick,
        int currentTick,
        String status,
        String triggerReason,
        String stateVersion,
        boolean baselineFeasible,
        String baselineFeasibilityReason,
        String feasibilityStatus,
        boolean capacityShortage,
        int additionalTrainsNeeded,
        double currentHeadwayMin,
        double recommendedHeadwayMin,
        int standbyTrainsToDeploy,
        int availableStandbyTrains,
        double costScoreBefore,
        double costScoreAfter,
        double objectiveScore,
        int candidateCount,
        String actionSummary,
        String explanation,
        OperatingPlanDto currentOperatingPlan,
        OperatingPlanDto recommendedOperatingPlan,
        Map<String, Double> recommendedHeadwayPerLine,
        ProjectedKpisDto baselineKpis,
        ProjectedKpisDto projectedOptimizedKpis,
        KpiDifferencesDto kpiDifferences,
        KpiComparisonDto kpiComparison,
        FormulaBreakdownDto formulaBreakdown
) {
}
