package com.metrointelligence.dto;

/**
 * Absolute and percentage comparison for a single operational KPI.
 * Safe against zero baselines: {@code improvementPct} is {@code null} when before == 0 and after != 0.
 *
 * <p>Sign convention for all wait/load/crowding/queue/denied metrics:
 * {@code delta = after - before} (negative means reduced),
 * {@code improvementPct = ((before - after) / before) * 100} (positive means improved/reduced).
 */
public record KpiMetricDeltaDto(
        String metric,
        String unit,
        double beforeValue,
        double afterValue,
        double delta,
        Double improvementPct,
        String percentageStatus
) {
}
