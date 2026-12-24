package com.metrointelligence.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.metrointelligence.dto.ActualKpiComparisonResponse;
import com.metrointelligence.dto.FormulaBreakdownDto;
import com.metrointelligence.dto.KpiComparisonDto;
import com.metrointelligence.dto.KpiDifferencesDto;
import com.metrointelligence.dto.KpiMetricDeltaDto;
import com.metrointelligence.dto.KpiSnapshotDto;
import com.metrointelligence.dto.OperatingPlanDto;
import com.metrointelligence.dto.OptimizationApplyRequest;
import com.metrointelligence.dto.OptimizationApplyResponse;
import com.metrointelligence.dto.OptimizationPreviewRequest;
import com.metrointelligence.dto.OptimizationPreviewResponse;
import com.metrointelligence.dto.ProjectedKpisDto;
import com.metrointelligence.entity.AlertEntity;
import com.metrointelligence.entity.MetroLineEntity;
import com.metrointelligence.entity.OptimizationResultEntity;
import com.metrointelligence.entity.PassengerQueueEntity;
import com.metrointelligence.entity.SimulationRunEntity;
import com.metrointelligence.entity.SimulationStateEntity;
import com.metrointelligence.entity.StationEntity;
import com.metrointelligence.entity.TrainPositionEntity;
import com.metrointelligence.exception.ResourceNotFoundException;
import com.metrointelligence.repository.AlertRepository;
import com.metrointelligence.repository.DisruptionRepository;
import com.metrointelligence.repository.MetroLineRepository;
import com.metrointelligence.repository.OptimizationResultRepository;
import com.metrointelligence.repository.PassengerQueueRepository;
import com.metrointelligence.repository.SimulationRunRepository;
import com.metrointelligence.repository.SimulationStateRepository;
import com.metrointelligence.repository.StationRepository;
import com.metrointelligence.repository.TrainPositionRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deterministic optimization engine computing optimal train headway and standby
 * deployment via explicit constraint bounds, candidate enumeration (0.5-min steps),
 * a 30-minute in-memory lookahead simulation, and weighted cost scoring J(k, h).
 *
 * <p>Guarantees:
 * <ul>
 *   <li>100% deterministic — identical input state produces identical output.</li>
 *   <li>No random numbers or fabricated demand — uses persisted queues and deterministic arrivals.</li>
 *   <li>Preview never mutates live simulation state.</li>
 *   <li>Apply validates a SHA-256 {@code stateVersion} fingerprint to reject stale previews.</li>
 * </ul>
 */
@Service
public class OptimizationService {

    private static final double HEADWAY_INCREMENT = 0.5;
    private static final int DEFAULT_HORIZON_TICKS = 30;
    private static final double DEFAULT_TARGET_LOAD = 0.80;
    private static final String PROJECTED_METRIC_TYPE = "PROJECTED_LOOKAHEAD";
    private static final Set<String> VALID_LINES = Set.of("BLUE", "RED");

    private final MetroLineRepository metroLineRepository;
    private final StationRepository stationRepository;
    private final SimulationRunRepository simulationRunRepository;
    private final SimulationStateRepository simulationStateRepository;
    private final TrainPositionRepository trainPositionRepository;
    private final PassengerQueueRepository passengerQueueRepository;
    private final DisruptionRepository disruptionRepository;
    private final OptimizationResultRepository optimizationResultRepository;
    private final AlertRepository alertRepository;
    private final PassengerFlowService passengerFlowService;
    private final ObjectMapper objectMapper;

    private final double weightWait;
    private final double weightCrowd;
    private final double weightDenied;
    private final double weightStandby;

    public OptimizationService(
            MetroLineRepository metroLineRepository,
            StationRepository stationRepository,
            SimulationRunRepository simulationRunRepository,
            SimulationStateRepository simulationStateRepository,
            TrainPositionRepository trainPositionRepository,
            PassengerQueueRepository passengerQueueRepository,
            DisruptionRepository disruptionRepository,
            OptimizationResultRepository optimizationResultRepository,
            AlertRepository alertRepository,
            PassengerFlowService passengerFlowService,
            ObjectMapper objectMapper,
            @Value("${metro.optimization.weight-wait:2.0}") double weightWait,
            @Value("${metro.optimization.weight-crowd:50.0}") double weightCrowd,
            @Value("${metro.optimization.weight-denied:1.5}") double weightDenied,
            @Value("${metro.optimization.weight-standby:0.8}") double weightStandby) {
        this.metroLineRepository = metroLineRepository;
        this.stationRepository = stationRepository;
        this.simulationRunRepository = simulationRunRepository;
        this.simulationStateRepository = simulationStateRepository;
        this.trainPositionRepository = trainPositionRepository;
        this.passengerQueueRepository = passengerQueueRepository;
        this.disruptionRepository = disruptionRepository;
        this.optimizationResultRepository = optimizationResultRepository;
        this.alertRepository = alertRepository;
        this.passengerFlowService = passengerFlowService;
        this.objectMapper = objectMapper;
        this.weightWait = weightWait;
        this.weightCrowd = weightCrowd;
        this.weightDenied = weightDenied;
        this.weightStandby = weightStandby;
    }

    public record LookaheadEvaluation(
            int standbyDeployed,
            double headwayMin,
            double avgWaitMin,
            double avgLoadPct,
            double maxLoadPct,
            double overcrowdingPenalty,
            int deniedBoardings,
            int finalWaitingPassengers,
            double objectiveScore
    ) {
    }

    @Transactional
    public OptimizationPreviewResponse preview(OptimizationPreviewRequest request) {
        SimulationRunEntity run = findRunOrThrow(request.runId());
        String lineCode = normalizeLineCode(request.lineCode());
        int horizonTicks = request.horizonTicks() != null ? request.horizonTicks() : DEFAULT_HORIZON_TICKS;
        double targetLoad = request.targetLoadFactor() != null ? request.targetLoadFactor() : DEFAULT_TARGET_LOAD;

        if (targetLoad <= 0.0 || targetLoad > 1.0) {
            throw new IllegalArgumentException("targetLoadFactor must be in (0, 1.0].");
        }

        MetroLineEntity line = metroLineRepository.findByCode(lineCode)
                .orElseThrow(() -> new ResourceNotFoundException("Metro line not found: " + lineCode));

        int currentTick = run.getCurrentTick();
        List<StationEntity> lineStations = stationRepository.findByLineCodeOrderBySequenceOrderAsc(lineCode);
        if (lineStations.isEmpty()) {
            throw new IllegalStateException("No stations configured for line " + lineCode);
        }

        double roundTripMin = line.getRoundTripMin().doubleValue();
        double minHeadway = line.getMinHeadwayMin().doubleValue();
        double maxHeadway = line.getMaxHeadwayMin().doubleValue();
        if (roundTripMin <= 0.0 || minHeadway <= 0.0 || maxHeadway < minHeadway) {
            throw new IllegalStateException("Invalid headway/cycle configuration for line " + lineCode);
        }

        List<TrainPositionEntity> allPositions =
                trainPositionRepository.findByRunIdAndTickOrderByIdAsc(run.getId(), currentTick);
        List<PassengerQueueEntity> allQueues =
                passengerQueueRepository.findByRunIdAndTickOrderByStationIdAsc(run.getId(), currentTick);

        List<TrainPositionEntity> linePositions = allPositions.stream()
                .filter(p -> lineCode.equals(p.getTrain().getLine().getCode()))
                .toList();
        if (linePositions.isEmpty()) {
            throw new IllegalStateException("No train positions recorded for line " + lineCode + " at tick " + currentTick);
        }

        int healthyActive = (int) linePositions.stream()
                .filter(p -> !Boolean.TRUE.equals(p.getTrain().getIsStandby())
                        && !"STANDBY".equals(p.getStatus())
                        && !"DISABLED".equals(p.getStatus())
                        && !"MAINTENANCE".equals(p.getStatus()))
                .count();
        int disabledCount = (int) linePositions.stream()
                .filter(p -> "DISABLED".equals(p.getStatus()))
                .count();
        int standbyAvailable = (int) linePositions.stream()
                .filter(p -> "STANDBY".equals(p.getStatus()))
                .count();

        int trainCapacity = linePositions.stream()
                .mapToInt(p -> p.getTrain().getCapacity())
                .min()
                .orElse(0);
        if (trainCapacity <= 0) {
            throw new IllegalStateException("Train capacity must be > 0 for line " + lineCode);
        }

        double currentHeadway = "BLUE".equals(lineCode)
                ? run.getBlueHeadwayMin().doubleValue()
                : run.getRedHeadwayMin().doubleValue();

        // Build identical deterministic initial queues and horizon arrivals matrix for all candidates
        Map<Long, Integer> initialWaitingByStation = new HashMap<>();
        for (PassengerQueueEntity q : allQueues) {
            initialWaitingByStation.put(q.getStation().getId(), q.getWaitingPassengers());
        }
        int[] initialQueues = lineStations.stream()
                .mapToInt(s -> initialWaitingByStation.getOrDefault(s.getId(), 0))
                .toArray();
        int[][] arrivalsMatrix = buildDeterministicArrivalsMatrix(
                run.getScenario(), currentTick, horizonTicks, lineStations);

        double peakArrivalRate = computePeakArrivalRatePerMin(arrivalsMatrix, lineStations.size(), horizonTicks);
        double capacityHeadway = (trainCapacity * targetLoad) / Math.max(peakArrivalRate, 1.0);
        double currentFleetMinHeadway = healthyActive > 0 ? (roundTripMin / healthyActive) : Double.POSITIVE_INFINITY;

        // Explicitly assess baseline (k=0, currentHeadway) feasibility
        boolean baselineFeasible = healthyActive > 0
                && currentHeadway + 1e-9 >= currentFleetMinHeadway
                && currentHeadway + 1e-9 >= minHeadway
                && currentHeadway - 1e-9 <= maxHeadway;
        String baselineFeasibilityReason = buildBaselineFeasibilityReason(
                healthyActive, currentHeadway, currentFleetMinHeadway, minHeadway, maxHeadway);

        // Evaluate baseline (k=0, currentHeadway) using the exact same demand matrix and objective formula
        LookaheadEvaluation baseline = evaluateCandidate(
                0, currentHeadway, lineStations, initialQueues, arrivalsMatrix,
                trainCapacity, targetLoad, horizonTicks);

        // Enumerate all strictly feasible (k, h) candidates satisfying [max(h_min, h_fleet(k)), h_max]
        List<LookaheadEvaluation> candidates = new ArrayList<>();
        for (int k = 0; k <= standbyAvailable; k++) {
            int fleetSize = healthyActive + k;
            if (fleetSize <= 0) {
                continue;
            }
            double fleetMinHeadway = roundTripMin / fleetSize;
            double lowerBound = Math.max(minHeadway, fleetMinHeadway);

            if (lowerBound > maxHeadway + 1e-9) {
                // Infeasible fleet configuration: cannot meet maxHeadway without more trains.
                continue;
            }

            // Round lower bound UP to next 0.5-min increment
            double firstHeadway = Math.ceil(lowerBound / HEADWAY_INCREMENT - 1e-9) * HEADWAY_INCREMENT;
            for (double h = firstHeadway; h <= maxHeadway + 1e-9; h += HEADWAY_INCREMENT) {
                double roundedH = round2(h);
                candidates.add(evaluateCandidate(
                        k, roundedH, lineStations, initialQueues, arrivalsMatrix,
                        trainCapacity, targetLoad, horizonTicks));
            }
        }

        if (candidates.isEmpty()) {
            double bestPossibleHeadway = (healthyActive + standbyAvailable) > 0
                    ? roundTripMin / (healthyActive + standbyAvailable)
                    : Double.POSITIVE_INFINITY;
            throw new IllegalStateException(String.format(
                    "No feasible optimization candidate exists for line %s: healthy=%d, standby=%d, "
                            + "best possible h_fleet=%s min exceeds configured maxHeadway=%.2f min.",
                    lineCode, healthyActive, standbyAvailable,
                    Double.isFinite(bestPossibleHeadway) ? String.format("%.2f", bestPossibleHeadway) : "UNBOUNDED",
                    maxHeadway));
        }

        LookaheadEvaluation best = candidates.stream()
                .min(Comparator.comparingDouble(LookaheadEvaluation::objectiveScore)
                        .thenComparingInt(LookaheadEvaluation::standbyDeployed)
                        .thenComparingDouble(LookaheadEvaluation::headwayMin))
                .orElseThrow();

        // Explicit demand-capacity feasibility assessment using h_cap = C * rho_target / lambda_max
        double bestFleetMinHeadway = roundTripMin / (healthyActive + standbyAvailable);
        double effectiveDemandFloor = Math.max(minHeadway, capacityHeadway);
        boolean capacityShortage = best.headwayMin() > capacityHeadway + 1e-9;
        int trainsRequiredForDemand = (int) Math.ceil(roundTripMin / effectiveDemandFloor);
        int additionalTrainsNeeded = capacityShortage
                ? Math.max(0, trainsRequiredForDemand - (healthyActive + standbyAvailable))
                : 0;
        String feasibilityStatus = capacityShortage ? "FEASIBLE_CAPACITY_SHORTAGE" : "OPTIMAL_FEASIBLE";

        String triggerReason = determineTriggerReason(run.getScenario(), disabledCount, baseline);
        String stateVersion = computeStateVersion(run, allPositions, allQueues);

        double waitReductionPct = baseline.avgWaitMin() > 0.0
                ? round2(((baseline.avgWaitMin() - best.avgWaitMin()) / baseline.avgWaitMin()) * 100.0)
                : 0.0;

        String actionSummary = buildActionSummary(
                lineCode, currentHeadway, best.headwayMin(), best.standbyDeployed());
        String explanation = buildExplanation(
                lineCode, candidates.size(), healthyActive, standbyAvailable,
                capacityHeadway, currentFleetMinHeadway, bestFleetMinHeadway,
                baseline, baselineFeasible, baselineFeasibilityReason,
                best, capacityShortage, additionalTrainsNeeded, triggerReason);

        Map<String, Double> recommendedPerLine = new LinkedHashMap<>();
        recommendedPerLine.put("BLUE", "BLUE".equals(lineCode) ? best.headwayMin() : run.getBlueHeadwayMin().doubleValue());
        recommendedPerLine.put("RED", "RED".equals(lineCode) ? best.headwayMin() : run.getRedHeadwayMin().doubleValue());

        FormulaBreakdownDto breakdown = new FormulaBreakdownDto(
                round2(peakArrivalRate),
                trainCapacity,
                round2(targetLoad),
                round2(capacityHeadway),
                round2(Double.isFinite(currentFleetMinHeadway) ? currentFleetMinHeadway : maxHeadway),
                round2(minHeadway),
                round2(maxHeadway),
                HEADWAY_INCREMENT,
                healthyActive,
                standbyAvailable,
                round2(roundTripMin),
                horizonTicks,
                weightWait,
                weightCrowd,
                weightDenied,
                weightStandby
        );

        String rationaleJson = serializeRationale(
                stateVersion, candidates.size(), baselineFeasible, feasibilityStatus,
                capacityShortage, additionalTrainsNeeded, explanation, breakdown);

        OptimizationResultEntity entity = new OptimizationResultEntity();
        entity.setRun(run);
        entity.setLine(line);
        entity.setTick(currentTick);
        entity.setStatus("PREVIEW");
        entity.setTriggerReason(triggerReason);
        entity.setCurrentHeadwayMin(bd(currentHeadway, 2));
        entity.setRecommendedHeadwayMin(bd(best.headwayMin(), 2));
        entity.setStandbyTrainsToDeploy(best.standbyDeployed());
        entity.setCostScoreBefore(bd(baseline.objectiveScore(), 3));
        entity.setCostScoreAfter(bd(best.objectiveScore(), 3));
        entity.setBeforeAvgWaitMin(bd(baseline.avgWaitMin(), 2));
        entity.setAfterAvgWaitMin(bd(best.avgWaitMin(), 2));
        entity.setBeforeMaxLoadPct(bd(baseline.maxLoadPct(), 2));
        entity.setAfterMaxLoadPct(bd(best.maxLoadPct(), 2));
        entity.setBeforeDeniedBoardings(baseline.deniedBoardings());
        entity.setAfterDeniedBoardings(best.deniedBoardings());
        entity.setActionSummary(truncate(actionSummary, 255));
        entity.setRationaleJson(rationaleJson);
        OptimizationResultEntity saved = optimizationResultRepository.save(entity);

        OperatingPlanDto currentPlan = new OperatingPlanDto(
                lineCode, round2(currentHeadway), healthyActive, standbyAvailable,
                run.getBlueHeadwayMin().doubleValue(), run.getRedHeadwayMin().doubleValue());
        OperatingPlanDto recommendedPlan = new OperatingPlanDto(
                lineCode, round2(best.headwayMin()), healthyActive + best.standbyDeployed(),
                standbyAvailable - best.standbyDeployed(),
                recommendedPerLine.get("BLUE"), recommendedPerLine.get("RED"));

        ProjectedKpisDto baselineKpis = new ProjectedKpisDto(
                PROJECTED_METRIC_TYPE, baseline.avgWaitMin(), baseline.avgLoadPct(),
                baseline.maxLoadPct(), baseline.overcrowdingPenalty(),
                baseline.deniedBoardings(), baseline.finalWaitingPassengers(),
                baseline.objectiveScore());
        ProjectedKpisDto optimizedKpis = new ProjectedKpisDto(
                PROJECTED_METRIC_TYPE, best.avgWaitMin(), best.avgLoadPct(),
                best.maxLoadPct(), best.overcrowdingPenalty(),
                best.deniedBoardings(), best.finalWaitingPassengers(),
                best.objectiveScore());

        KpiDifferencesDto deltas = new KpiDifferencesDto(
                round2(best.avgWaitMin() - baseline.avgWaitMin()),
                waitReductionPct,
                round2(best.maxLoadPct() - baseline.maxLoadPct()),
                best.deniedBoardings() - baseline.deniedBoardings(),
                round3(best.objectiveScore() - baseline.objectiveScore())
        );

        KpiComparisonDto comparison = new KpiComparisonDto(
                baseline.avgWaitMin(), best.avgWaitMin(), waitReductionPct,
                baseline.maxLoadPct(), best.maxLoadPct(),
                baseline.deniedBoardings(), best.deniedBoardings()
        );

        return new OptimizationPreviewResponse(
                saved.getId(),
                run.getId(),
                lineCode,
                currentTick,
                currentTick,
                "PREVIEW",
                triggerReason,
                stateVersion,
                baselineFeasible,
                baselineFeasibilityReason,
                feasibilityStatus,
                capacityShortage,
                additionalTrainsNeeded,
                round2(currentHeadway),
                round2(best.headwayMin()),
                best.standbyDeployed(),
                standbyAvailable,
                baseline.objectiveScore(),
                best.objectiveScore(),
                best.objectiveScore(),
                candidates.size(),
                actionSummary,
                explanation,
                currentPlan,
                recommendedPlan,
                recommendedPerLine,
                baselineKpis,
                optimizedKpis,
                deltas,
                comparison,
                breakdown
        );
    }

    @Transactional
    public OptimizationApplyResponse apply(OptimizationApplyRequest request) {
        SimulationRunEntity run = findRunOrThrow(request.runId());
        if ("COMPLETED".equals(run.getStatus())) {
            throw new IllegalStateException("Cannot apply optimization to a COMPLETED simulation run.");
        }

        OptimizationResultEntity result = optimizationResultRepository.findById(request.optimizationId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Optimization preview not found: " + request.optimizationId()));

        if (!result.getRun().getId().equals(run.getId())) {
            throw new IllegalArgumentException(
                    "Optimization preview " + request.optimizationId() + " does not belong to run " + run.getId());
        }
        if (!"PREVIEW".equals(result.getStatus())) {
            throw new IllegalStateException(
                    "Optimization " + request.optimizationId() + " cannot be applied from status " + result.getStatus());
        }

        int currentTick = run.getCurrentTick();
        List<TrainPositionEntity> allPositions =
                trainPositionRepository.findByRunIdAndTickOrderByIdAsc(run.getId(), currentTick);
        List<PassengerQueueEntity> allQueues =
                passengerQueueRepository.findByRunIdAndTickOrderByStationIdAsc(run.getId(), currentTick);

        String storedVersion = extractStateVersion(result.getRationaleJson());
        String currentVersion = computeStateVersion(run, allPositions, allQueues);

        if (storedVersion == null || !storedVersion.equals(currentVersion)) {
            throw new IllegalStateException(
                    "Optimization preview " + result.getId()
                            + " is stale because simulation state changed since tick " + result.getTick()
                            + ". Generate a new preview before applying.");
        }
        if (request.stateVersion() != null && !request.stateVersion().isBlank()
                && !request.stateVersion().equals(currentVersion)) {
            throw new IllegalStateException(
                    "Provided stateVersion does not match current simulation state. Preview is stale.");
        }

        SimulationStateEntity state = simulationStateRepository.findByRunIdAndTick(run.getId(), currentTick)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Simulation state not found for runId=" + run.getId() + ", tick=" + currentTick));
        KpiSnapshotDto beforeActual = toKpiSnapshot(state);

        String lineCode = result.getLine().getCode();
        BigDecimal appliedHeadway = result.getRecommendedHeadwayMin();
        if ("BLUE".equals(lineCode)) {
            run.setBlueHeadwayMin(appliedHeadway);
        } else {
            run.setRedHeadwayMin(appliedHeadway);
        }
        simulationRunRepository.save(run);

        // Deploy up to standbyTrainsToDeploy available standby trains on the target line
        int toDeploy = result.getStandbyTrainsToDeploy();
        List<TrainPositionEntity> lineStandby = allPositions.stream()
                .filter(p -> lineCode.equals(p.getTrain().getLine().getCode())
                        && "STANDBY".equals(p.getStatus()))
                .sorted(Comparator.comparing(p -> p.getTrain().getId()))
                .toList();

        if (lineStandby.size() < toDeploy) {
            throw new IllegalStateException(
                    "Insufficient standby trains available on " + lineCode + " (need " + toDeploy
                            + ", found " + lineStandby.size() + "). Preview is stale.");
        }

        List<String> deployedCodes = new ArrayList<>();
        for (int i = 0; i < toDeploy; i++) {
            TrainPositionEntity pos = lineStandby.get(i);
            pos.setStatus("ACTIVE");
            pos.setDwellRemainingTicks(0);
            trainPositionRepository.save(pos);
            deployedCodes.add(pos.getTrain().getTrainCode());
        }

        // Update state marker & actual snapshot
        state.setOptimizationApplied(true);
        SimulationStateEntity savedState = simulationStateRepository.save(state);
        KpiSnapshotDto afterActual = toKpiSnapshot(savedState);

        Instant appliedAt = Instant.now();
        result.setStatus("APPLIED");
        result.setAppliedAt(appliedAt);
        result.setRationaleJson(mergeRationaleEntry(
                result.getRationaleJson(),
                "actualBeforeSnapshot",
                Map.of("beforeTick", currentTick, "kpis", beforeActual)));
        optimizationResultRepository.save(result);

        emitAppliedAlert(run, currentTick, lineCode, result.getActionSummary());

        Map<String, Double> appliedHeadways = new LinkedHashMap<>();
        appliedHeadways.put("BLUE", run.getBlueHeadwayMin().doubleValue());
        appliedHeadways.put("RED", run.getRedHeadwayMin().doubleValue());

        return new OptimizationApplyResponse(
                result.getId(),
                run.getId(),
                lineCode,
                "APPLIED",
                appliedHeadway.doubleValue(),
                appliedHeadways,
                deployedCodes,
                deployedCodes.size(),
                currentTick,
                beforeActual,
                afterActual,
                "ACTUAL_SNAPSHOT_AT_APPLY_NOT_30MIN_PROJECTION",
                appliedAt.toString(),
                "Optimization plan applied to " + lineCode + " line (headway "
                        + appliedHeadway.doubleValue() + " min, standby deployed: " + deployedCodes.size() + ")."
        );
    }

    /**
     * Compares actual persisted KPIs captured immediately before applying an optimization
     * against actual KPIs measured on a subsequent simulation tick of the SAME run.
     * Clearly separates actual measured KPIs from the original 30-minute preview projection
     * and handles zero baseline values safely without division-by-zero.
     */
    @Transactional
    public ActualKpiComparisonResponse compareActualKpis(Long optimizationId, Integer requestedAfterTick) {
        OptimizationResultEntity result = optimizationResultRepository.findById(optimizationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Optimization result not found: " + optimizationId));

        if (!"APPLIED".equals(result.getStatus())) {
            throw new IllegalStateException(
                    "Optimization " + optimizationId + " must be APPLIED before computing actual before/after comparison (current status: "
                            + result.getStatus() + ").");
        }

        Long runId = result.getRun().getId();
        int beforeTick = result.getTick();
        String lineCode = result.getLine().getCode();

        SimulationStateEntity beforeState = simulationStateRepository.findByRunIdAndTick(runId, beforeTick)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Baseline simulation state missing for runId=" + runId + ", beforeTick=" + beforeTick));
        KpiSnapshotDto beforeKpis = toKpiSnapshot(beforeState);

        ActualKpiComparisonResponse.ProjectedComparisonSummary projected =
                new ActualKpiComparisonResponse.ProjectedComparisonSummary(
                        "PROJECTED_30MIN_LOOKAHEAD",
                        result.getBeforeAvgWaitMin().doubleValue(),
                        result.getAfterAvgWaitMin().doubleValue(),
                        result.getBeforeMaxLoadPct().doubleValue(),
                        result.getAfterMaxLoadPct().doubleValue(),
                        result.getBeforeDeniedBoardings(),
                        result.getAfterDeniedBoardings(),
                        result.getCostScoreBefore().doubleValue(),
                        result.getCostScoreAfter().doubleValue()
                );

        SimulationStateEntity afterState;
        if (requestedAfterTick != null) {
            if (requestedAfterTick < beforeTick) {
                throw new IllegalArgumentException(
                        "afterTick (" + requestedAfterTick + ") must be >= beforeTick (" + beforeTick + ").");
            }
            afterState = simulationStateRepository.findByRunIdAndTick(runId, requestedAfterTick)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Post-apply simulation state not found for runId=" + runId
                                    + ", afterTick=" + requestedAfterTick));
        } else {
            List<SimulationStateEntity> postApplyStates =
                    simulationStateRepository.findByRunIdOrderByTickAsc(runId).stream()
                            .filter(s -> s.getTick() > beforeTick)
                            .toList();
            if (postApplyStates.isEmpty()) {
                return new ActualKpiComparisonResponse(
                        result.getId(),
                        runId,
                        lineCode,
                        "PENDING_POST_APPLY_TICKS",
                        "ACTUAL_MEASURED_SIMULATION_SNAPSHOT",
                        beforeTick,
                        null,
                        null,
                        beforeKpis,
                        null,
                        List.of(),
                        projected,
                        "Optimization was applied at tick " + beforeTick
                                + ". Advance at least 1 simulation tick to measure actual post-optimization KPIs."
                );
            }
            afterState = postApplyStates.get(postApplyStates.size() - 1);
        }

        int afterTick = afterState.getTick();
        KpiSnapshotDto afterKpis = toKpiSnapshot(afterState);
        List<KpiMetricDeltaDto> deltas = computeMetricDeltas(beforeKpis, afterKpis);

        String comparisonStatus = afterTick == beforeTick ? "SAME_TICK_NO_ELAPSED_SIMULATION" : "MEASURED";
        String message = afterTick == beforeTick
                ? "Before and after reference the same tick (" + beforeTick + "). Advance simulation ticks to observe operational effects."
                : "Actual KPI comparison measured on run " + runId + " between tick " + beforeTick
                        + " (before apply) and tick " + afterTick + " (" + (afterTick - beforeTick) + " tick(s) elapsed).";

        // Persist latest actual comparison snapshot inside existing rationale_json column (no extra tables).
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("comparisonStatus", comparisonStatus);
        snapshot.put("metricType", "ACTUAL_MEASURED_SIMULATION_SNAPSHOT");
        snapshot.put("beforeTick", beforeTick);
        snapshot.put("afterTick", afterTick);
        snapshot.put("ticksElapsed", afterTick - beforeTick);
        snapshot.put("actualBeforeKpis", beforeKpis);
        snapshot.put("actualAfterKpis", afterKpis);
        snapshot.put("metricDeltas", deltas);
        snapshot.put("measuredAt", Instant.now().toString());
        result.setRationaleJson(mergeRationaleEntry(
                result.getRationaleJson(), "actualComparisonSnapshot", snapshot));
        optimizationResultRepository.save(result);

        return new ActualKpiComparisonResponse(
                result.getId(),
                runId,
                lineCode,
                comparisonStatus,
                "ACTUAL_MEASURED_SIMULATION_SNAPSHOT",
                beforeTick,
                afterTick,
                afterTick - beforeTick,
                beforeKpis,
                afterKpis,
                deltas,
                projected,
                message
        );
    }

    List<KpiMetricDeltaDto> computeMetricDeltas(KpiSnapshotDto before, KpiSnapshotDto after) {
        return List.of(
                buildMetricDelta("avgWaitTimeMin", "min", before.avgWaitTimeMin(), after.avgWaitTimeMin()),
                buildMetricDelta("avgTrainLoadPct", "%", before.avgTrainLoadPct(), after.avgTrainLoadPct()),
                buildMetricDelta("maxTrainLoadPct", "%", before.maxTrainLoadPct(), after.maxTrainLoadPct()),
                buildMetricDelta("avgCrowdingPct", "%", before.avgCrowdingPct(), after.avgCrowdingPct()),
                buildMetricDelta("totalWaitingPassengers", "pax", before.totalWaitingPassengers(), after.totalWaitingPassengers()),
                buildMetricDelta("deniedBoardingsTotal", "pax", before.deniedBoardingsTotal(), after.deniedBoardingsTotal()),
                buildMetricDelta("deniedBoardingsTick", "pax", before.deniedBoardingsTick(), after.deniedBoardingsTick())
        );
    }

    private KpiMetricDeltaDto buildMetricDelta(String metric, String unit, double beforeVal, double afterVal) {
        double delta = round2(afterVal - beforeVal);
        Double improvementPct;
        String percentageStatus;

        if (Math.abs(beforeVal) < 1e-9) {
            if (Math.abs(afterVal) < 1e-9) {
                improvementPct = 0.0;
                percentageStatus = "UNCHANGED_ZERO_BASELINE";
            } else {
                improvementPct = null;
                percentageStatus = "UNDEFINED_ZERO_BASELINE";
            }
        } else if (Math.abs(afterVal - beforeVal) < 1e-9) {
            improvementPct = 0.0;
            percentageStatus = "UNCHANGED";
        } else {
            improvementPct = round2(((beforeVal - afterVal) / beforeVal) * 100.0);
            percentageStatus = "CALCULATED";
        }

        return new KpiMetricDeltaDto(metric, unit, round2(beforeVal), round2(afterVal), delta, improvementPct, percentageStatus);
    }

    private String mergeRationaleEntry(String existingJson, String key, Object value) {
        try {
            ObjectNode root = (existingJson != null && !existingJson.isBlank())
                    ? (ObjectNode) objectMapper.readTree(existingJson)
                    : objectMapper.createObjectNode();
            root.set(key, objectMapper.valueToTree(value));
            return objectMapper.writeValueAsString(root);
        } catch (JsonProcessingException | ClassCastException ex) {
            return existingJson != null ? existingJson : "{}";
        }
    }

    LookaheadEvaluation evaluateCandidate(
            int standbyDeployed,
            double headwayMin,
            List<StationEntity> lineStations,
            int[] initialQueues,
            int[][] arrivalsMatrix,
            int trainCapacity,
            double targetLoadFactor,
            int horizonTicks) {

        int stationCount = lineStations.size();
        int[] waiting = initialQueues.clone();
        double departureAccumulator = 0.0;

        double waitSumMinutes = 0.0;
        double loadSum = 0.0;
        double maxLoad = 0.0;
        int loadSamples = 0;
        double excessSqSum = 0.0;
        int totalDemand = 0;
        for (int q : initialQueues) {
            totalDemand += q;
        }
        int totalBoarded = 0;

        for (int t = 0; t < horizonTicks; t++) {
            for (int s = 0; s < stationCount; s++) {
                int arrived = arrivalsMatrix[t][s];
                waiting[s] += arrived;
                totalDemand += arrived;
            }

            departureAccumulator += (1.0 / headwayMin);
            int trainsPassing = (int) Math.floor(departureAccumulator + 1e-9);
            if (trainsPassing > 0) {
                departureAccumulator -= trainsPassing;
            }

            for (int trip = 0; trip < trainsPassing; trip++) {
                int onboard = 0;
                for (int s = 0; s < stationCount; s++) {
                    StationEntity station = lineStations.get(s);
                    boolean isTerminal = station.getSequenceOrder() == 1 || station.getSequenceOrder() == 6;
                    double alightRatio = isTerminal ? 0.65 : (Boolean.TRUE.equals(station.getIsInterchange()) ? 0.35 : 0.25);
                    onboard = Math.max(0, onboard - (int) Math.round(onboard * alightRatio));

                    int demandBefore = waiting[s];
                    int available = Math.max(0, trainCapacity - onboard);
                    int boarded = Math.min(demandBefore, available);

                    onboard += boarded;
                    waiting[s] = demandBefore - boarded;
                    totalBoarded += boarded;

                    double loadRatio = (double) onboard / trainCapacity;
                    loadSum += loadRatio;
                    loadSamples++;
                    maxLoad = Math.max(maxLoad, loadRatio);
                    if (loadRatio > targetLoadFactor) {
                        double excess = loadRatio - targetLoadFactor;
                        excessSqSum += excess * excess;
                    }
                }
            }

            // Little's Law: every passenger still waiting on a platform accumulates 1 minute of delay this tick
            for (int s = 0; s < stationCount; s++) {
                waitSumMinutes += waiting[s];
            }
        }

        int finalWaiting = 0;
        for (int q : waiting) {
            finalWaiting += q;
        }
        // Conservation of passengers (no multi-train double-counting): unserved = initial + arrivals - boarded
        int unservedDenied = Math.max(0, totalDemand - totalBoarded);

        double queueWaitPerPax = totalDemand > 0 ? (waitSumMinutes / totalDemand) : 0.0;
        double avgWait = (headwayMin / 2.0) + queueWaitPerPax;
        double avgLoadPct = loadSamples > 0 ? (loadSum / loadSamples) * 100.0 : 0.0;
        double maxLoadPct = maxLoad * 100.0;

        double objective = weightWait * avgWait
                + weightCrowd * excessSqSum
                + weightDenied * (unservedDenied / 10.0)
                + weightStandby * standbyDeployed;

        return new LookaheadEvaluation(
                standbyDeployed,
                round2(headwayMin),
                round2(avgWait),
                round2(avgLoadPct),
                round2(maxLoadPct),
                round3(excessSqSum),
                unservedDenied,
                finalWaiting,
                round3(objective)
        );
    }

    private int[][] buildDeterministicArrivalsMatrix(
            String scenario,
            int currentTick,
            int horizonTicks,
            List<StationEntity> lineStations) {
        int[][] matrix = new int[horizonTicks][lineStations.size()];
        for (int t = 0; t < horizonTicks; t++) {
            int futureTick = currentTick + t + 1;
            for (int s = 0; s < lineStations.size(); s++) {
                matrix[t][s] = passengerFlowService.computeDeterministicArrivals(
                        futureTick, scenario, lineStations.get(s));
            }
        }
        return matrix;
    }

    private double computePeakArrivalRatePerMin(int[][] matrix, int stationCount, int horizonTicks) {
        double maxLineTotalPerMin = 0.0;
        for (int t = 0; t < horizonTicks; t++) {
            int sum = 0;
            for (int s = 0; s < stationCount; s++) {
                sum += matrix[t][s];
            }
            maxLineTotalPerMin = Math.max(maxLineTotalPerMin, sum);
        }
        // Conservative peak segment arrival rate (~65% of simultaneous line arrivals sharing peak corridor)
        return Math.max(1.0, maxLineTotalPerMin * 0.65);
    }

    private String computeStateVersion(
            SimulationRunEntity run,
            List<TrainPositionEntity> positions,
            List<PassengerQueueEntity> queues) {
        StringBuilder sb = new StringBuilder();
        sb.append(run.getId()).append('|')
                .append(run.getCurrentTick()).append('|')
                .append(run.getScenario()).append('|')
                .append(run.getBlueHeadwayMin().toPlainString()).append('|')
                .append(run.getRedHeadwayMin().toPlainString()).append('|')
                .append(disruptionRepository.findByRunIdAndIsActiveTrueOrderByTickStartedAsc(run.getId()).size())
                .append('|');
        positions.stream()
                .sorted(Comparator.comparing(p -> p.getTrain().getId()))
                .forEach(p -> sb.append(p.getTrain().getTrainCode()).append(':').append(p.getStatus()).append(','));
        sb.append('|');
        queues.stream()
                .sorted(Comparator.comparing(q -> q.getStation().getId()))
                .forEach(q -> sb.append(q.getStation().getStationCode()).append(':').append(q.getWaitingPassengers()).append(','));

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).substring(0, 16);
        } catch (NoSuchAlgorithmException ex) {
            return Integer.toHexString(sb.toString().hashCode());
        }
    }

    private String determineTriggerReason(String scenario, int disabledCount, LookaheadEvaluation baseline) {
        if (disabledCount > 0 || "BREAKDOWN".equals(scenario)) {
            return "TRAIN_BREAKDOWN";
        }
        if (baseline.deniedBoardings() > 0 || baseline.maxLoadPct() > 80.0 || "PEAK_HOUR".equals(scenario)) {
            return "PEAK_CROWDING";
        }
        return "ROUTINE_OPTIMIZATION";
    }

    private String buildActionSummary(String lineCode, double currentH, double bestH, int standbyDeploy) {
        String lineName = "BLUE".equals(lineCode) ? "Blue Line" : "Red Line";
        if (standbyDeploy > 0) {
            return String.format(
                    "Set %s headway from %.1f to %.1f min and deploy %d standby train(s).",
                    lineName, currentH, bestH, standbyDeploy);
        }
        return String.format(
                "Set %s headway from %.1f to %.1f min (no standby deployment required).",
                lineName, currentH, bestH);
    }

    private String buildBaselineFeasibilityReason(
            int healthyActive,
            double currentHeadway,
            double currentFleetMinHeadway,
            double minHeadway,
            double maxHeadway) {
        if (healthyActive <= 0) {
            return "INFEASIBLE: zero healthy active trains available.";
        }
        if (currentHeadway + 1e-9 < currentFleetMinHeadway) {
            return String.format(
                    "INFEASIBLE: current headway %.2f min is below fleet minimum h_fleet=%.2f min (requires additional train).",
                    currentHeadway, currentFleetMinHeadway);
        }
        if (currentHeadway + 1e-9 < minHeadway) {
            return String.format(
                    "INFEASIBLE: current headway %.2f min violates safety minimum %.2f min.",
                    currentHeadway, minHeadway);
        }
        if (currentHeadway - 1e-9 > maxHeadway) {
            return String.format(
                    "INFEASIBLE: current headway %.2f min exceeds maxHeadway %.2f min.",
                    currentHeadway, maxHeadway);
        }
        return "FEASIBLE";
    }

    private String buildExplanation(
            String lineCode,
            int candidateCount,
            int healthyActive,
            int standbyAvailable,
            double hCap,
            double currentFleetMin,
            double bestFleetMin,
            LookaheadEvaluation baseline,
            boolean baselineFeasible,
            String baselineReason,
            LookaheadEvaluation best,
            boolean capacityShortage,
            int additionalTrainsNeeded,
            String triggerReason) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(
                "Evaluated %d feasible (k, h) plans for %s (%s). "
                        + "With %d healthy active train(s) and %d standby available, "
                        + "h_cap=%.2f min, current h_fleet=%s min, best h_fleet=%.2f min. "
                        + "Selected headway=%.1f min with k=%d standby train(s) yielding lowest feasible objective J=%.3f "
                        + "(baseline projected J=%.3f).",
                candidateCount, lineCode, triggerReason,
                healthyActive, standbyAvailable, hCap,
                Double.isFinite(currentFleetMin) ? String.format("%.2f", currentFleetMin) : "UNBOUNDED",
                bestFleetMin,
                best.headwayMin(), best.standbyDeployed(),
                best.objectiveScore(), baseline.objectiveScore()));
        if (!baselineFeasible) {
            sb.append(" Baseline note: ").append(baselineReason);
        }
        if (capacityShortage) {
            sb.append(String.format(
                    " CAPACITY SHORTAGE: selected headway %.1f min exceeds demand-capacity headway h_cap=%.2f min "
                            + "(estimated additional train(s) required beyond current fleet: %d).",
                    best.headwayMin(), hCap, additionalTrainsNeeded));
        }
        return sb.toString();
    }

    private String serializeRationale(
            String stateVersion,
            int candidateCount,
            boolean baselineFeasible,
            String feasibilityStatus,
            boolean capacityShortage,
            int additionalTrainsNeeded,
            String explanation,
            FormulaBreakdownDto breakdown) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("stateVersion", stateVersion);
        map.put("candidateCount", candidateCount);
        map.put("baselineFeasible", baselineFeasible);
        map.put("feasibilityStatus", feasibilityStatus);
        map.put("capacityShortage", capacityShortage);
        map.put("additionalTrainsNeeded", additionalTrainsNeeded);
        map.put("explanation", explanation);
        map.put("formulaBreakdown", breakdown);
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException ex) {
            return "{}";
        }
    }

    private String extractStateVersion(String rationaleJson) {
        if (rationaleJson == null || rationaleJson.isBlank()) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(rationaleJson);
            JsonNode v = node.get("stateVersion");
            return v != null && !v.isNull() ? v.asText() : null;
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    private void emitAppliedAlert(SimulationRunEntity run, int tick, String lineCode, String summary) {
        AlertEntity alert = new AlertEntity();
        alert.setRun(run);
        alert.setTick(tick);
        alert.setAlertType("OPTIMIZATION_APPLIED");
        alert.setSeverity("INFO");
        alert.setEntityType("LINE");
        alert.setEntityRef(lineCode);
        alert.setMessage(truncate(summary, 255));
        alert.setAcknowledged(false);
        alertRepository.save(alert);
    }

    private SimulationRunEntity findRunOrThrow(Long runId) {
        return simulationRunRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Simulation run not found: " + runId));
    }

    private String normalizeLineCode(String raw) {
        if (raw == null || raw.isBlank()) {
            return "BLUE";
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if (!VALID_LINES.contains(normalized)) {
            throw new IllegalArgumentException("lineCode must be BLUE or RED.");
        }
        return normalized;
    }

    private KpiSnapshotDto toKpiSnapshot(SimulationStateEntity state) {
        return new KpiSnapshotDto(
                state.getAvgWaitTimeMin().doubleValue(),
                state.getMaxTrainLoadPct().doubleValue(),
                state.getAvgTrainLoadPct().doubleValue(),
                state.getAvgCrowdingPct().doubleValue(),
                state.getTotalWaitingPassengers(),
                state.getDeniedBoardingsTick(),
                state.getDeniedBoardingsTotal(),
                state.getActiveDisruptions(),
                state.getHighRiskTrains()
        );
    }

    private static String truncate(String value, int maxLen) {
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }

    private static double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static double round3(double value) {
        return BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP).doubleValue();
    }

    private static BigDecimal bd(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
    }
}
