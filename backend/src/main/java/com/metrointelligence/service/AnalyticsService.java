package com.metrointelligence.service;

import com.metrointelligence.dto.TimeseriesPointDto;
import com.metrointelligence.dto.TimeseriesResponse;
import com.metrointelligence.entity.FailurePredictionEntity;
import com.metrointelligence.entity.SimulationStateEntity;
import com.metrointelligence.exception.ResourceNotFoundException;
import com.metrointelligence.repository.FailurePredictionRepository;
import com.metrointelligence.repository.SimulationRunRepository;
import com.metrointelligence.repository.SimulationStateRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Builds chronological analytics time-series strictly from persisted
 * simulation_states and failure_predictions records (no hardcoded or random values).
 */
@Service
public class AnalyticsService {

    private final SimulationRunRepository simulationRunRepository;
    private final SimulationStateRepository simulationStateRepository;
    private final FailurePredictionRepository failurePredictionRepository;

    public AnalyticsService(
            SimulationRunRepository simulationRunRepository,
            SimulationStateRepository simulationStateRepository,
            FailurePredictionRepository failurePredictionRepository) {
        this.simulationRunRepository = simulationRunRepository;
        this.simulationStateRepository = simulationStateRepository;
        this.failurePredictionRepository = failurePredictionRepository;
    }

    @Transactional(readOnly = true)
    public TimeseriesResponse getTimeseries(
            Long runId,
            int lastTicks,
            Integer fromTick,
            Integer toTick) {
        if (!simulationRunRepository.existsById(runId)) {
            throw new ResourceNotFoundException("Simulation run not found: " + runId);
        }
        if (lastTicks < 1 || lastTicks > 300) {
            throw new IllegalArgumentException("lastTicks must be between 1 and 300.");
        }
        if (fromTick != null && fromTick < 0) {
            throw new IllegalArgumentException("fromTick must be >= 0.");
        }
        if (toTick != null && toTick < 0) {
            throw new IllegalArgumentException("toTick must be >= 0.");
        }
        if (fromTick != null && toTick != null && fromTick > toTick) {
            throw new IllegalArgumentException("fromTick must be <= toTick.");
        }

        List<SimulationStateEntity> states = simulationStateRepository.findByRunIdOrderByTickAsc(runId);
        if (states.isEmpty()) {
            return new TimeseriesResponse(runId, List.of());
        }

        List<SimulationStateEntity> filtered = states.stream()
                .filter(s -> fromTick == null || s.getTick() >= fromTick)
                .filter(s -> toTick == null || s.getTick() <= toTick)
                .toList();

        if (filtered.size() > lastTicks) {
            filtered = filtered.subList(filtered.size() - lastTicks, filtered.size());
        }

        // Aggregate real failure probabilities per tick (null when no predictions exist yet for that tick).
        Map<Integer, DoubleSummaryStatistics> riskStatsByTick =
                failurePredictionRepository.findByRunIdOrderByTickAsc(runId).stream()
                        .collect(Collectors.groupingBy(
                                FailurePredictionEntity::getTick,
                                Collectors.summarizingDouble(fp -> fp.getFailureProbability().doubleValue())
                        ));

        List<TimeseriesPointDto> points = filtered.stream()
                .map(s -> {
                    DoubleSummaryStatistics stats = riskStatsByTick.get(s.getTick());
                    Double avgRisk = (stats != null && stats.getCount() > 0) ? round4(stats.getAverage()) : null;
                    Double maxRisk = (stats != null && stats.getCount() > 0) ? round4(stats.getMax()) : null;
                    return new TimeseriesPointDto(
                            s.getTick(),
                            s.getSimClockTime(),
                            s.getScenario(),
                            s.getAvgWaitTimeMin().doubleValue(),
                            s.getMaxTrainLoadPct().doubleValue(),
                            s.getAvgTrainLoadPct().doubleValue(),
                            s.getAvgCrowdingPct().doubleValue(),
                            s.getTotalWaitingPassengers(),
                            s.getDeniedBoardingsTick(),
                            s.getDeniedBoardingsTotal(),
                            s.getActiveDisruptions(),
                            s.getHighRiskTrains(),
                            Boolean.TRUE.equals(s.getOptimizationApplied()),
                            avgRisk,
                            maxRisk
                    );
                })
                .toList();

        return new TimeseriesResponse(runId, points);
    }

    private static double round4(double value) {
        return BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP).doubleValue();
    }
}
