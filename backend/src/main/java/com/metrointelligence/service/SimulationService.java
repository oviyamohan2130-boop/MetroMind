package com.metrointelligence.service;

import com.metrointelligence.dto.AlertDto;
import com.metrointelligence.dto.CreateRunRequest;
import com.metrointelligence.dto.DisruptionDto;
import com.metrointelligence.dto.KpiSnapshotDto;
import com.metrointelligence.dto.PassengerQueueDto;
import com.metrointelligence.dto.ScenarioResponse;
import com.metrointelligence.dto.SimulationRunResponse;
import com.metrointelligence.dto.SimulationStateResponse;
import com.metrointelligence.dto.TickResponse;
import com.metrointelligence.dto.TrainStateDto;
import com.metrointelligence.entity.AlertEntity;
import com.metrointelligence.entity.DisruptionEntity;
import com.metrointelligence.entity.FailurePredictionEntity;
import com.metrointelligence.entity.MetroLineEntity;
import com.metrointelligence.entity.PassengerQueueEntity;
import com.metrointelligence.entity.RouteConnectionEntity;
import com.metrointelligence.entity.SimulationRunEntity;
import com.metrointelligence.entity.SimulationStateEntity;
import com.metrointelligence.entity.StationEntity;
import com.metrointelligence.entity.TrainEntity;
import com.metrointelligence.entity.TrainPositionEntity;
import com.metrointelligence.exception.ResourceNotFoundException;
import com.metrointelligence.repository.AlertRepository;
import com.metrointelligence.repository.DisruptionRepository;
import com.metrointelligence.repository.FailurePredictionRepository;
import com.metrointelligence.repository.MetroLineRepository;
import com.metrointelligence.repository.PassengerQueueRepository;
import com.metrointelligence.repository.RouteConnectionRepository;
import com.metrointelligence.repository.SimulationRunRepository;
import com.metrointelligence.repository.SimulationStateRepository;
import com.metrointelligence.repository.StationRepository;
import com.metrointelligence.repository.TrainPositionRepository;
import com.metrointelligence.repository.TrainRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deterministic discrete-tick metro simulation engine backed strictly by existing
 * MySQL JPA entities and repositories. Uses simulation ticks (1 tick = 1 minute),
 * never real-time thread sleeping.
 */
@Service
public class SimulationService {

    private static final Set<String> VALID_SCENARIOS = Set.of("NORMAL", "PEAK_HOUR", "BREAKDOWN");
    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String DEFAULT_BREAKDOWN_TRAIN = "B-02";

    private final MetroLineRepository metroLineRepository;
    private final StationRepository stationRepository;
    private final RouteConnectionRepository routeConnectionRepository;
    private final TrainRepository trainRepository;
    private final SimulationRunRepository simulationRunRepository;
    private final SimulationStateRepository simulationStateRepository;
    private final TrainPositionRepository trainPositionRepository;
    private final PassengerQueueRepository passengerQueueRepository;
    private final FailurePredictionRepository failurePredictionRepository;
    private final DisruptionRepository disruptionRepository;
    private final AlertRepository alertRepository;
    private final PassengerFlowService passengerFlowService;
    private final TelemetryService telemetryService;

    public SimulationService(
            MetroLineRepository metroLineRepository,
            StationRepository stationRepository,
            RouteConnectionRepository routeConnectionRepository,
            TrainRepository trainRepository,
            SimulationRunRepository simulationRunRepository,
            SimulationStateRepository simulationStateRepository,
            TrainPositionRepository trainPositionRepository,
            PassengerQueueRepository passengerQueueRepository,
            FailurePredictionRepository failurePredictionRepository,
            DisruptionRepository disruptionRepository,
            AlertRepository alertRepository,
            PassengerFlowService passengerFlowService,
            TelemetryService telemetryService) {
        this.metroLineRepository = metroLineRepository;
        this.stationRepository = stationRepository;
        this.routeConnectionRepository = routeConnectionRepository;
        this.trainRepository = trainRepository;
        this.simulationRunRepository = simulationRunRepository;
        this.simulationStateRepository = simulationStateRepository;
        this.trainPositionRepository = trainPositionRepository;
        this.passengerQueueRepository = passengerQueueRepository;
        this.failurePredictionRepository = failurePredictionRepository;
        this.disruptionRepository = disruptionRepository;
        this.alertRepository = alertRepository;
        this.passengerFlowService = passengerFlowService;
        this.telemetryService = telemetryService;
    }

    @Transactional
    public SimulationRunResponse createRun(CreateRunRequest request) {
        String scenario = normalizeScenario(request != null && request.scenario() != null
                ? request.scenario()
                : "NORMAL");
        String name = (request != null && request.name() != null && !request.name().isBlank())
                ? request.name().trim()
                : "Simulation Run (" + scenario + ")";
        String startTime = validateStartTime(request != null ? request.simStartTime() : null);

        List<MetroLineEntity> lines = metroLineRepository.findAllByOrderByIdAsc();
        List<StationEntity> stations = stationRepository.findAllWithLineOrderByIdAsc();
        List<TrainEntity> trains = trainRepository.findAllWithLineOrderByIdAsc();

        BigDecimal blueHeadway = findBaseHeadway(lines, "BLUE");
        BigDecimal redHeadway = findBaseHeadway(lines, "RED");

        SimulationRunEntity run = new SimulationRunEntity();
        run.setName(name);
        run.setScenario(scenario);
        run.setStatus("CREATED");
        run.setCurrentTick(0);
        run.setSimStartTime(startTime);
        run.setSimClockTime(startTime);
        run.setBlueHeadwayMin(blueHeadway);
        run.setRedHeadwayMin(redHeadway);
        run = simulationRunRepository.save(run);

        List<TrainPositionEntity> initialPositions = initializeTrainPositions(run, stations, trains);
        List<PassengerQueueEntity> initialQueues = passengerFlowService.initializeQueues(run, stations);

        int activeDisruptions = 0;
        if ("BREAKDOWN".equals(scenario)) {
            applyBreakdownScenario(run, initialPositions, 0);
            trainPositionRepository.saveAll(initialPositions);
            activeDisruptions = disruptionRepository.findByRunIdAndIsActiveTrueOrderByTickStartedAsc(run.getId()).size();
        }

        SimulationStateEntity initialState = buildAndSaveState(
                run, 0, initialPositions, initialQueues, 0, 0, activeDisruptions, 0);
        assert initialState != null;

        return toRunResponse(run);
    }

    @Transactional
    public TickResponse advanceTicks(Long runId, int steps) {
        if (steps < 1 || steps > 60) {
            throw new IllegalArgumentException("steps must be between 1 and 60.");
        }

        SimulationRunEntity run = findRunOrThrow(runId);
        if ("PAUSED".equals(run.getStatus())) {
            throw new IllegalStateException("Simulation run " + runId + " is PAUSED. Resume it before advancing ticks.");
        }

        int previousTick = run.getCurrentTick();
        run.setStatus("RUNNING");

        List<StationEntity> stations = stationRepository.findAllWithLineOrderByIdAsc();
        List<RouteConnectionEntity> connections = routeConnectionRepository.findAllWithStationsOrderByIdAsc();
        Map<String, List<StationEntity>> stationsByLine = groupStationsByLine(stations);
        Map<String, BigDecimal> travelTimeByEdge = buildTravelTimeMap(connections);

        List<TrainPositionEntity> prevPositions = trainPositionRepository.findByRunIdAndTickOrderByIdAsc(runId, previousTick);
        List<PassengerQueueEntity> prevQueues = passengerQueueRepository.findByRunIdAndTickOrderByStationIdAsc(runId, previousTick);
        SimulationStateEntity prevState = simulationStateRepository.findByRunIdAndTick(runId, previousTick).orElse(null);
        int runningDeniedTotal = prevState != null ? prevState.getDeniedBoardingsTotal() : 0;

        int totalNewAlerts = 0;
        String lastModelSource = FailureClientService.FALLBACK_MODEL_SOURCE;
        SimulationStateEntity latestState = prevState;

        for (int s = 1; s <= steps; s++) {
            int nextTick = previousTick + s;
            run.setCurrentTick(nextTick);
            run.setSimClockTime(formatClock(run.getSimStartTime(), nextTick));

            // 1. Move trains deterministically using route_connections travel times
            List<TrainPositionEntity> currentPositions = advanceTrainPositions(
                    run, nextTick, prevPositions, stationsByLine, travelTimeByEdge);

            // 2. Process passenger arrivals, alighting, boarding, denied boardings, and station crowding alerts
            PassengerFlowService.FlowTickResult flowResult = passengerFlowService.processTick(
                    run, nextTick, stations, prevQueues, currentPositions);

            // Save updated train loads/positions after boarding
            currentPositions = trainPositionRepository.saveAll(currentPositions);

            // 3. Generate deterministic telemetry, call existing FailureClientService, persist predictions + HIGH alerts
            TelemetryService.TelemetryTickResult telemetryResult = telemetryService.generateEvaluateAndPersist(
                    run, nextTick, currentPositions);

            runningDeniedTotal += flowResult.deniedBoardingsTick();
            totalNewAlerts += flowResult.newAlertsCount() + telemetryResult.newAlertsCount();
            lastModelSource = telemetryResult.modelSource();

            int activeDisruptions = disruptionRepository
                    .findByRunIdAndIsActiveTrueOrderByTickStartedAsc(runId).size();

            latestState = buildAndSaveState(
                    run,
                    nextTick,
                    currentPositions,
                    flowResult.queues(),
                    flowResult.deniedBoardingsTick(),
                    runningDeniedTotal,
                    activeDisruptions,
                    telemetryResult.highRiskCount()
            );

            prevPositions = currentPositions;
            prevQueues = flowResult.queues();
        }

        simulationRunRepository.save(run);

        return new TickResponse(
                run.getId(),
                previousTick,
                run.getCurrentTick(),
                steps,
                run.getSimClockTime(),
                run.getScenario(),
                totalNewAlerts,
                lastModelSource,
                toKpiDto(latestState)
        );
    }

    @Transactional
    public SimulationRunResponse pauseRun(Long runId) {
        SimulationRunEntity run = findRunOrThrow(runId);
        run.setStatus("PAUSED");
        return toRunResponse(simulationRunRepository.save(run));
    }

    @Transactional
    public SimulationRunResponse resumeRun(Long runId) {
        SimulationRunEntity run = findRunOrThrow(runId);
        run.setStatus("RUNNING");
        return toRunResponse(simulationRunRepository.save(run));
    }

    @Transactional
    public ScenarioResponse changeScenario(Long runId, String rawScenario) {
        SimulationRunEntity run = findRunOrThrow(runId);
        String newScenario = normalizeScenario(rawScenario);
        String previousScenario = run.getScenario();
        int tick = run.getCurrentTick();

        run.setScenario(newScenario);
        simulationRunRepository.save(run);

        List<TrainPositionEntity> latestPositions =
                trainPositionRepository.findByRunIdAndTickOrderByIdAsc(runId, tick);

        if ("BREAKDOWN".equals(newScenario)) {
            applyBreakdownScenario(run, latestPositions, tick);
            trainPositionRepository.saveAll(latestPositions);
        } else if ("BREAKDOWN".equals(previousScenario)) {
            resolveActiveBreakdownDisruptions(run, latestPositions, tick);
            trainPositionRepository.saveAll(latestPositions);
        }

        simulationStateRepository.findByRunIdAndTick(runId, tick).ifPresent(state -> {
            state.setScenario(newScenario);
            int activeDisruptions = disruptionRepository
                    .findByRunIdAndIsActiveTrueOrderByTickStartedAsc(runId).size();
            state.setActiveDisruptions(activeDisruptions);
            simulationStateRepository.save(state);
        });

        return new ScenarioResponse(
                run.getId(),
                previousScenario,
                newScenario,
                tick,
                run.getSimClockTime(),
                "Scenario switched to " + newScenario
        );
    }

    @Transactional(readOnly = true)
    public SimulationStateResponse getSimulationState(Long runId) {
        SimulationRunEntity run = findRunOrThrow(runId);
        int tick = run.getCurrentTick();

        SimulationStateEntity state = simulationStateRepository.findByRunIdAndTick(runId, tick)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Simulation state not found for runId=" + runId + ", tick=" + tick));

        List<PassengerQueueEntity> queues =
                passengerQueueRepository.findByRunIdAndTickOrderByStationIdAsc(runId, tick);
        List<TrainPositionEntity> positions =
                trainPositionRepository.findByRunIdAndTickOrderByIdAsc(runId, tick);
        List<FailurePredictionEntity> predictions =
                failurePredictionRepository.findByRunIdAndTickOrderByTrainIdAsc(runId, tick);
        List<DisruptionEntity> activeDisruptions =
                disruptionRepository.findByRunIdAndIsActiveTrueOrderByTickStartedAsc(runId);
        List<AlertEntity> recentAlerts =
                alertRepository.findByRunIdOrderByTickDescIdDesc(runId);

        Map<Long, FailurePredictionEntity> predByTrainId = new HashMap<>();
        for (FailurePredictionEntity fp : predictions) {
            predByTrainId.put(fp.getTrain().getId(), fp);
        }

        return new SimulationStateResponse(
                run.getId(),
                run.getName(),
                run.getScenario(),
                run.getStatus(),
                tick,
                run.getSimClockTime(),
                run.getBlueHeadwayMin().doubleValue(),
                run.getRedHeadwayMin().doubleValue(),
                toKpiDto(state),
                queues.stream().map(this::toQueueDto).toList(),
                positions.stream().map(p -> toTrainStateDto(p, predByTrainId.get(p.getTrain().getId()))).toList(),
                activeDisruptions.stream().map(this::toDisruptionDto).toList(),
                recentAlerts.stream().limit(20).map(this::toAlertDto).toList()
        );
    }

    private List<TrainPositionEntity> initializeTrainPositions(
            SimulationRunEntity run,
            List<StationEntity> stations,
            List<TrainEntity> trains) {
        Map<String, StationEntity> stationByCode = new HashMap<>();
        for (StationEntity s : stations) {
            stationByCode.put(s.getStationCode(), s);
        }

        record SeedSlot(String curr, String next, String dir, String progress, int onboard, String status) {}
        Map<String, SeedSlot> initialSlots = Map.ofEntries(
                Map.entry("B-01", new SeedSlot("BL-01", "BL-02", "FORWARD", "0.00", 60, "ACTIVE")),
                Map.entry("B-02", new SeedSlot("BL-02", "BL-03", "FORWARD", "33.00", 90, "ACTIVE")),
                Map.entry("B-03", new SeedSlot("BL-03", "BL-04", "FORWARD", "66.00", 105, "ACTIVE")),
                Map.entry("B-04", new SeedSlot("BL-05", "BL-04", "REVERSE", "33.00", 75, "ACTIVE")),
                Map.entry("B-05", new SeedSlot("BL-04", "BL-03", "REVERSE", "0.00", 80, "ACTIVE")),
                Map.entry("SP-01", new SeedSlot("BL-01", null, "FORWARD", "0.00", 0, "STANDBY")),
                Map.entry("R-01", new SeedSlot("RD-01", "RD-02", "FORWARD", "0.00", 55, "ACTIVE")),
                Map.entry("R-02", new SeedSlot("RD-02", "RD-03", "FORWARD", "33.00", 85, "ACTIVE")),
                Map.entry("R-03", new SeedSlot("RD-03", "RD-04", "FORWARD", "66.00", 95, "ACTIVE")),
                Map.entry("R-04", new SeedSlot("RD-05", "RD-04", "REVERSE", "33.00", 70, "ACTIVE")),
                Map.entry("R-05", new SeedSlot("RD-04", "RD-03", "REVERSE", "0.00", 75, "ACTIVE")),
                Map.entry("SP-02", new SeedSlot("RD-01", null, "FORWARD", "0.00", 0, "STANDBY"))
        );

        List<TrainPositionEntity> positions = new ArrayList<>();
        for (TrainEntity train : trains) {
            SeedSlot slot = initialSlots.get(train.getTrainCode());
            StationEntity curr = slot != null
                    ? stationByCode.get(slot.curr())
                    : stations.get(0);
            StationEntity next = (slot != null && slot.next() != null)
                    ? stationByCode.get(slot.next())
                    : null;

            TrainPositionEntity pos = new TrainPositionEntity();
            pos.setRun(run);
            pos.setTrain(train);
            pos.setTick(0);
            pos.setCurrentStation(curr);
            pos.setNextStation(next);
            pos.setDirection(slot != null ? slot.dir() : "FORWARD");
            pos.setProgressPct(new BigDecimal(slot != null ? slot.progress() : "0.00"));
            int onboard = slot != null ? slot.onboard() : 0;
            pos.setOnboardPassengers(onboard);
            double loadPct = train.getCapacity() > 0 ? (onboard * 100.0) / train.getCapacity() : 0.0;
            pos.setLoadFactorPct(bd2(loadPct));
            pos.setDelayMin(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            pos.setStatus(slot != null ? slot.status() : train.getDefaultStatus());
            pos.setDwellRemainingTicks(0);
            positions.add(pos);
        }
        return trainPositionRepository.saveAll(positions);
    }

    private List<TrainPositionEntity> advanceTrainPositions(
            SimulationRunEntity run,
            int nextTick,
            List<TrainPositionEntity> prevPositions,
            Map<String, List<StationEntity>> stationsByLine,
            Map<String, BigDecimal> travelTimeByEdge) {

        List<TrainPositionEntity> nextPositions = new ArrayList<>(prevPositions.size());

        for (TrainPositionEntity prev : prevPositions) {
            TrainPositionEntity next = new TrainPositionEntity();
            next.setRun(run);
            next.setTrain(prev.getTrain());
            next.setTick(nextTick);
            next.setOnboardPassengers(prev.getOnboardPassengers());
            next.setLoadFactorPct(prev.getLoadFactorPct());
            next.setDelayMin(prev.getDelayMin());

            if ("STANDBY".equals(prev.getStatus())) {
                next.setCurrentStation(prev.getCurrentStation());
                next.setNextStation(null);
                next.setDirection(prev.getDirection());
                next.setProgressPct(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                next.setStatus("STANDBY");
                next.setDwellRemainingTicks(0);
                nextPositions.add(next);
                continue;
            }

            if ("DISABLED".equals(prev.getStatus())) {
                next.setCurrentStation(prev.getCurrentStation());
                next.setNextStation(prev.getNextStation());
                next.setDirection(prev.getDirection());
                next.setProgressPct(prev.getProgressPct());
                next.setDelayMin(prev.getDelayMin().add(BigDecimal.ONE).setScale(2, RoundingMode.HALF_UP));
                next.setStatus("DISABLED");
                next.setDwellRemainingTicks(0);
                nextPositions.add(next);
                continue;
            }

            if (prev.getDwellRemainingTicks() > 0) {
                next.setCurrentStation(prev.getCurrentStation());
                next.setNextStation(prev.getNextStation());
                next.setDirection(prev.getDirection());
                next.setProgressPct(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                next.setDwellRemainingTicks(prev.getDwellRemainingTicks() - 1);
                next.setStatus(next.getDwellRemainingTicks() == 0 ? "ACTIVE" : "BOARDING");
                nextPositions.add(next);
                continue;
            }

            StationEntity currentStation = prev.getCurrentStation();
            StationEntity targetStation = prev.getNextStation();
            String direction = prev.getDirection();

            if (targetStation == null) {
                List<StationEntity> lineStations = stationsByLine.getOrDefault(
                        prev.getTrain().getLine().getCode(), List.of());
                DirectionTarget resolved = resolveNextStation(lineStations, currentStation, direction);
                targetStation = resolved.nextStation();
                direction = resolved.direction();
            }

            double travelMin = lookupTravelTime(travelTimeByEdge, currentStation, targetStation);
            double progress = prev.getProgressPct().doubleValue() + (100.0 / travelMin);

            if (progress >= 100.0 && targetStation != null) {
                List<StationEntity> lineStations = stationsByLine.getOrDefault(
                        prev.getTrain().getLine().getCode(), List.of());
                DirectionTarget afterArrival = resolveNextStation(lineStations, targetStation, direction);
                next.setCurrentStation(targetStation);
                next.setNextStation(afterArrival.nextStation());
                next.setDirection(afterArrival.direction());
                next.setProgressPct(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                next.setStatus("BOARDING");
                next.setDwellRemainingTicks(1);
            } else {
                next.setCurrentStation(currentStation);
                next.setNextStation(targetStation);
                next.setDirection(direction);
                next.setProgressPct(bd2(Math.min(progress, 99.99)));
                next.setStatus("ACTIVE");
                next.setDwellRemainingTicks(0);
            }

            nextPositions.add(next);
        }

        return nextPositions;
    }

    private void applyBreakdownScenario(
            SimulationRunEntity run,
            List<TrainPositionEntity> positions,
            int tick) {
        TrainPositionEntity target = positions.stream()
                .filter(p -> DEFAULT_BREAKDOWN_TRAIN.equals(p.getTrain().getTrainCode()))
                .findFirst()
                .orElse(positions.stream()
                        .filter(p -> !Boolean.TRUE.equals(p.getTrain().getIsStandby()))
                        .findFirst()
                        .orElse(null));

        if (target == null) {
            return;
        }

        target.setStatus("DISABLED");
        target.setDwellRemainingTicks(0);

        List<DisruptionEntity> active =
                disruptionRepository.findByRunIdAndIsActiveTrueOrderByTickStartedAsc(run.getId());
        boolean alreadyExists = active.stream()
                .anyMatch(d -> "TRAIN_BREAKDOWN".equals(d.getDisruptionType())
                        && d.getTrain() != null
                        && d.getTrain().getId().equals(target.getTrain().getId()));

        if (!alreadyExists) {
            DisruptionEntity disruption = new DisruptionEntity();
            disruption.setRun(run);
            disruption.setDisruptionType("TRAIN_BREAKDOWN");
            disruption.setSeverity("HIGH");
            disruption.setTrain(target.getTrain());
            disruption.setStation(target.getCurrentStation());
            disruption.setTickStarted(tick);
            disruption.setIsActive(true);
            disruption.setDescription(String.format(
                    "Simulated breakdown on train %s near %s.",
                    target.getTrain().getTrainCode(),
                    target.getCurrentStation().getStationCode()));
            disruptionRepository.save(disruption);

            AlertEntity alert = new AlertEntity();
            alert.setRun(run);
            alert.setTick(tick);
            alert.setAlertType("BREAKDOWN");
            alert.setSeverity("CRITICAL");
            alert.setEntityType("TRAIN");
            alert.setEntityRef(target.getTrain().getTrainCode());
            alert.setMessage(disruption.getDescription());
            alert.setAcknowledged(false);
            alertRepository.save(alert);
        }
    }

    private void resolveActiveBreakdownDisruptions(
            SimulationRunEntity run,
            List<TrainPositionEntity> positions,
            int tick) {
        List<DisruptionEntity> active =
                disruptionRepository.findByRunIdAndIsActiveTrueOrderByTickStartedAsc(run.getId());
        for (DisruptionEntity d : active) {
            if ("TRAIN_BREAKDOWN".equals(d.getDisruptionType())) {
                d.setIsActive(false);
                d.setTickResolved(tick);
                disruptionRepository.save(d);
                if (d.getTrain() != null) {
                    positions.stream()
                            .filter(p -> p.getTrain().getId().equals(d.getTrain().getId())
                                    && "DISABLED".equals(p.getStatus()))
                            .forEach(p -> p.setStatus("ACTIVE"));
                }
            }
        }
    }

    private SimulationStateEntity buildAndSaveState(
            SimulationRunEntity run,
            int tick,
            List<TrainPositionEntity> positions,
            List<PassengerQueueEntity> queues,
            int deniedTick,
            int deniedTotal,
            int activeDisruptions,
            int highRiskTrains) {

        double avgWait = queues.stream()
                .mapToDouble(q -> q.getAvgWaitMin().doubleValue())
                .average()
                .orElse(0.0);
        double avgCrowding = queues.stream()
                .mapToDouble(q -> q.getCrowdingPct().doubleValue())
                .average()
                .orElse(0.0);
        int totalWaiting = queues.stream()
                .mapToInt(PassengerQueueEntity::getWaitingPassengers)
                .sum();

        List<TrainPositionEntity> activeTrains = positions.stream()
                .filter(p -> !"STANDBY".equals(p.getStatus()))
                .toList();
        double maxLoad = activeTrains.stream()
                .mapToDouble(p -> p.getLoadFactorPct().doubleValue())
                .max()
                .orElse(0.0);
        double avgLoad = activeTrains.stream()
                .mapToDouble(p -> p.getLoadFactorPct().doubleValue())
                .average()
                .orElse(0.0);

        SimulationStateEntity state = new SimulationStateEntity();
        state.setRun(run);
        state.setTick(tick);
        state.setSimClockTime(run.getSimClockTime());
        state.setScenario(run.getScenario());
        state.setAvgWaitTimeMin(bd2(avgWait));
        state.setMaxTrainLoadPct(bd2(maxLoad));
        state.setAvgTrainLoadPct(bd2(avgLoad));
        state.setAvgCrowdingPct(bd2(avgCrowding));
        state.setTotalWaitingPassengers(totalWaiting);
        state.setDeniedBoardingsTick(deniedTick);
        state.setDeniedBoardingsTotal(deniedTotal);
        state.setActiveDisruptions(activeDisruptions);
        state.setHighRiskTrains(highRiskTrains);
        state.setOptimizationApplied(false);
        return simulationStateRepository.save(state);
    }

    private record DirectionTarget(StationEntity nextStation, String direction) {}

    private DirectionTarget resolveNextStation(
            List<StationEntity> lineStations,
            StationEntity current,
            String direction) {
        int idx = -1;
        for (int i = 0; i < lineStations.size(); i++) {
            if (lineStations.get(i).getId().equals(current.getId())) {
                idx = i;
                break;
            }
        }
        if (idx == -1 || lineStations.size() < 2) {
            return new DirectionTarget(null, direction);
        }
        if ("FORWARD".equals(direction)) {
            if (idx < lineStations.size() - 1) {
                return new DirectionTarget(lineStations.get(idx + 1), "FORWARD");
            }
            return new DirectionTarget(lineStations.get(idx - 1), "REVERSE");
        } else {
            if (idx > 0) {
                return new DirectionTarget(lineStations.get(idx - 1), "REVERSE");
            }
            return new DirectionTarget(lineStations.get(idx + 1), "FORWARD");
        }
    }

    private Map<String, List<StationEntity>> groupStationsByLine(List<StationEntity> stations) {
        Map<String, List<StationEntity>> grouped = new HashMap<>();
        for (StationEntity s : stations) {
            grouped.computeIfAbsent(s.getLine().getCode(), k -> new ArrayList<>()).add(s);
        }
        grouped.values().forEach(list -> list.sort((a, b) -> Integer.compare(a.getSequenceOrder(), b.getSequenceOrder())));
        return grouped;
    }

    private Map<String, BigDecimal> buildTravelTimeMap(List<RouteConnectionEntity> connections) {
        Map<String, BigDecimal> map = new HashMap<>();
        for (RouteConnectionEntity rc : connections) {
            if (!"TRACK".equals(rc.getConnectionType())) {
                continue;
            }
            String a = rc.getFromStation().getStationCode();
            String b = rc.getToStation().getStationCode();
            map.put(a + "->" + b, rc.getTravelTimeMin());
            map.put(b + "->" + a, rc.getTravelTimeMin());
        }
        return map;
    }

    private double lookupTravelTime(
            Map<String, BigDecimal> travelTimeByEdge,
            StationEntity from,
            StationEntity to) {
        if (from == null || to == null) {
            return 3.0;
        }
        BigDecimal time = travelTimeByEdge.get(from.getStationCode() + "->" + to.getStationCode());
        return time != null && time.doubleValue() > 0 ? time.doubleValue() : 3.0;
    }

    private BigDecimal findBaseHeadway(List<MetroLineEntity> lines, String code) {
        return lines.stream()
                .filter(l -> code.equals(l.getCode()))
                .map(MetroLineEntity::getBaseHeadwayMin)
                .findFirst()
                .orElse(new BigDecimal("6.00"));
    }

    private SimulationRunEntity findRunOrThrow(Long runId) {
        return simulationRunRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Simulation run not found: " + runId));
    }

    private String normalizeScenario(String raw) {
        String normalized = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
        if (!VALID_SCENARIOS.contains(normalized)) {
            throw new IllegalArgumentException("scenario must be one of NORMAL, PEAK_HOUR, BREAKDOWN");
        }
        return normalized;
    }

    private String validateStartTime(String raw) {
        if (raw == null || raw.isBlank()) {
            return "08:00";
        }
        try {
            return LocalTime.parse(raw.trim(), CLOCK_FORMAT).format(CLOCK_FORMAT);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("simStartTime must be formatted as HH:mm");
        }
    }

    private String formatClock(String startTime, int tick) {
        return LocalTime.parse(startTime, CLOCK_FORMAT).plusMinutes(tick).format(CLOCK_FORMAT);
    }

    private SimulationRunResponse toRunResponse(SimulationRunEntity run) {
        return new SimulationRunResponse(
                run.getId(),
                run.getName(),
                run.getScenario(),
                run.getStatus(),
                run.getCurrentTick(),
                run.getSimClockTime(),
                run.getBlueHeadwayMin().doubleValue(),
                run.getRedHeadwayMin().doubleValue(),
                run.getCreatedAt() != null ? run.getCreatedAt().toString() : null
        );
    }

    private KpiSnapshotDto toKpiDto(SimulationStateEntity state) {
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

    private PassengerQueueDto toQueueDto(PassengerQueueEntity q) {
        return new PassengerQueueDto(
                q.getStation().getId(),
                q.getStation().getStationCode(),
                q.getStation().getName(),
                q.getStation().getLine().getCode(),
                q.getWaitingPassengers(),
                q.getStation().getPlatformCapacity(),
                q.getArrivedThisTick(),
                q.getBoardedThisTick(),
                q.getAlightedThisTick(),
                q.getDeniedBoardings(),
                q.getCrowdingPct().doubleValue(),
                q.getAvgWaitMin().doubleValue()
        );
    }

    private TrainStateDto toTrainStateDto(TrainPositionEntity p, FailurePredictionEntity fp) {
        return new TrainStateDto(
                p.getTrain().getId(),
                p.getTrain().getTrainCode(),
                p.getTrain().getLine().getCode(),
                p.getStatus(),
                Boolean.TRUE.equals(p.getTrain().getIsStandby()),
                p.getCurrentStation().getStationCode(),
                p.getNextStation() != null ? p.getNextStation().getStationCode() : null,
                p.getDirection(),
                p.getProgressPct().doubleValue(),
                p.getOnboardPassengers(),
                p.getTrain().getCapacity(),
                p.getLoadFactorPct().doubleValue(),
                p.getDelayMin().doubleValue(),
                fp != null ? fp.getFailureProbability().doubleValue() : null,
                fp != null ? fp.getRiskLevel() : null
        );
    }

    private DisruptionDto toDisruptionDto(DisruptionEntity d) {
        return new DisruptionDto(
                d.getId(),
                d.getRun().getId(),
                d.getDisruptionType(),
                d.getSeverity(),
                d.getTrain() != null ? d.getTrain().getTrainCode() : null,
                d.getStation() != null ? d.getStation().getStationCode() : null,
                d.getTickStarted(),
                d.getTickResolved(),
                Boolean.TRUE.equals(d.getIsActive()),
                d.getDescription()
        );
    }

    private AlertDto toAlertDto(AlertEntity a) {
        return new AlertDto(
                a.getId(),
                a.getRun().getId(),
                a.getTick(),
                a.getAlertType(),
                a.getSeverity(),
                a.getEntityType(),
                a.getEntityRef(),
                a.getMessage(),
                Boolean.TRUE.equals(a.getAcknowledged()),
                a.getCreatedAt() != null ? a.getCreatedAt().toString() : null
        );
    }

    private static BigDecimal bd2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
