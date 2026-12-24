package com.metrointelligence.service;

import com.metrointelligence.dto.CreateDisruptionRequest;
import com.metrointelligence.dto.DisruptionDto;
import com.metrointelligence.dto.ResolveDisruptionResponse;
import com.metrointelligence.entity.AlertEntity;
import com.metrointelligence.entity.DisruptionEntity;
import com.metrointelligence.entity.PassengerQueueEntity;
import com.metrointelligence.entity.SimulationRunEntity;
import com.metrointelligence.entity.StationEntity;
import com.metrointelligence.entity.TrainEntity;
import com.metrointelligence.entity.TrainPositionEntity;
import com.metrointelligence.exception.ResourceNotFoundException;
import com.metrointelligence.repository.AlertRepository;
import com.metrointelligence.repository.DisruptionRepository;
import com.metrointelligence.repository.PassengerQueueRepository;
import com.metrointelligence.repository.SimulationRunRepository;
import com.metrointelligence.repository.SimulationStateRepository;
import com.metrointelligence.repository.StationRepository;
import com.metrointelligence.repository.TrainPositionRepository;
import com.metrointelligence.repository.TrainRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists and resolves operational disruptions on existing simulation runs,
 * applies disruption effects directly to the persisted latest tick snapshot,
 * and emits deduplicated alerts.
 */
@Service
public class DisruptionService {

    private static final Set<String> VALID_TYPES = Set.of(
            "TRAIN_BREAKDOWN", "PASSENGER_SURGE", "SPEED_RESTRICTION");
    private static final Set<String> VALID_SEVERITIES = Set.of("LOW", "MEDIUM", "HIGH");

    private final DisruptionRepository disruptionRepository;
    private final AlertRepository alertRepository;
    private final SimulationRunRepository simulationRunRepository;
    private final SimulationStateRepository simulationStateRepository;
    private final TrainRepository trainRepository;
    private final StationRepository stationRepository;
    private final TrainPositionRepository trainPositionRepository;
    private final PassengerQueueRepository passengerQueueRepository;

    public DisruptionService(
            DisruptionRepository disruptionRepository,
            AlertRepository alertRepository,
            SimulationRunRepository simulationRunRepository,
            SimulationStateRepository simulationStateRepository,
            TrainRepository trainRepository,
            StationRepository stationRepository,
            TrainPositionRepository trainPositionRepository,
            PassengerQueueRepository passengerQueueRepository) {
        this.disruptionRepository = disruptionRepository;
        this.alertRepository = alertRepository;
        this.simulationRunRepository = simulationRunRepository;
        this.simulationStateRepository = simulationStateRepository;
        this.trainRepository = trainRepository;
        this.stationRepository = stationRepository;
        this.trainPositionRepository = trainPositionRepository;
        this.passengerQueueRepository = passengerQueueRepository;
    }

    @Transactional
    public DisruptionDto createDisruption(CreateDisruptionRequest request) {
        String type = normalizeEnum(request.disruptionType(), VALID_TYPES, "disruptionType");
        String severity = normalizeEnum(request.severity(), VALID_SEVERITIES, "severity");

        SimulationRunEntity run = simulationRunRepository.findById(request.runId())
                .orElseThrow(() -> new ResourceNotFoundException("Simulation run not found: " + request.runId()));

        TrainEntity train = null;
        if (request.trainCode() != null && !request.trainCode().isBlank()) {
            String code = request.trainCode().trim();
            train = trainRepository.findByTrainCode(code)
                    .orElseThrow(() -> new ResourceNotFoundException("Train not found: " + code));
        }

        StationEntity station = null;
        if (request.stationCode() != null && !request.stationCode().isBlank()) {
            String code = request.stationCode().trim();
            station = stationRepository.findByStationCode(code)
                    .orElseThrow(() -> new ResourceNotFoundException("Station not found: " + code));
        }

        if ("TRAIN_BREAKDOWN".equals(type) && train == null) {
            throw new IllegalArgumentException("trainCode is required for TRAIN_BREAKDOWN disruption.");
        }
        if ("PASSENGER_SURGE".equals(type) && station == null) {
            throw new IllegalArgumentException("stationCode is required for PASSENGER_SURGE disruption.");
        }

        int currentTick = run.getCurrentTick();

        DisruptionEntity entity = new DisruptionEntity();
        entity.setRun(run);
        entity.setDisruptionType(type);
        entity.setSeverity(severity);
        entity.setTrain(train);
        entity.setStation(station);
        entity.setTickStarted(currentTick);
        entity.setIsActive(true);
        entity.setDescription(request.description().trim());
        DisruptionEntity saved = disruptionRepository.save(entity);

        applyDisruptionEffects(run, currentTick, type, severity, train, station);
        syncActiveDisruptionCount(run.getId(), currentTick);
        emitAlertIfNotDuplicate(run, currentTick, type, severity, train, station, saved.getDescription());

        return toDto(saved);
    }

    @Transactional
    public ResolveDisruptionResponse resolveDisruption(Long disruptionId) {
        DisruptionEntity disruption = disruptionRepository.findById(disruptionId)
                .orElseThrow(() -> new ResourceNotFoundException("Disruption not found: " + disruptionId));

        if (!Boolean.TRUE.equals(disruption.getIsActive())) {
            throw new IllegalStateException("Disruption " + disruptionId + " is already resolved.");
        }

        SimulationRunEntity run = disruption.getRun();
        int currentTick = run.getCurrentTick();

        disruption.setIsActive(false);
        disruption.setTickResolved(currentTick);
        disruptionRepository.save(disruption);

        String restoredTrainCode = null;
        if ("TRAIN_BREAKDOWN".equals(disruption.getDisruptionType()) && disruption.getTrain() != null) {
            Long trainId = disruption.getTrain().getId();
            List<TrainPositionEntity> positions =
                    trainPositionRepository.findByRunIdAndTickOrderByIdAsc(run.getId(), currentTick);
            for (TrainPositionEntity pos : positions) {
                if (pos.getTrain().getId().equals(trainId) && "DISABLED".equals(pos.getStatus())) {
                    pos.setStatus("ACTIVE");
                    trainPositionRepository.save(pos);
                    restoredTrainCode = disruption.getTrain().getTrainCode();
                }
            }
        }

        syncActiveDisruptionCount(run.getId(), currentTick);

        return new ResolveDisruptionResponse(
                disruption.getId(),
                run.getId(),
                false,
                disruption.getTickStarted(),
                currentTick,
                restoredTrainCode,
                "Disruption resolved and service restored"
        );
    }

    private void applyDisruptionEffects(
            SimulationRunEntity run,
            int tick,
            String type,
            String severity,
            TrainEntity train,
            StationEntity station) {
        if ("TRAIN_BREAKDOWN".equals(type) && train != null) {
            List<TrainPositionEntity> positions =
                    trainPositionRepository.findByRunIdAndTickOrderByIdAsc(run.getId(), tick);
            for (TrainPositionEntity pos : positions) {
                if (pos.getTrain().getId().equals(train.getId())) {
                    pos.setStatus("DISABLED");
                    pos.setDwellRemainingTicks(0);
                    trainPositionRepository.save(pos);
                }
            }
        } else if ("PASSENGER_SURGE".equals(type) && station != null) {
            int surge = switch (severity) {
                case "HIGH" -> 100;
                case "MEDIUM" -> 60;
                default -> 30;
            };
            List<PassengerQueueEntity> queues =
                    passengerQueueRepository.findByRunIdAndTickOrderByStationIdAsc(run.getId(), tick);
            for (PassengerQueueEntity q : queues) {
                if (q.getStation().getId().equals(station.getId())) {
                    int updatedWaiting = q.getWaitingPassengers() + surge;
                    q.setWaitingPassengers(updatedWaiting);
                    double crowdingPct = station.getPlatformCapacity() > 0
                            ? (updatedWaiting * 100.0) / station.getPlatformCapacity()
                            : 0.0;
                    q.setCrowdingPct(BigDecimal.valueOf(crowdingPct).setScale(2, RoundingMode.HALF_UP));
                    passengerQueueRepository.save(q);
                }
            }
        } else if ("SPEED_RESTRICTION".equals(type) && train != null) {
            BigDecimal penalty = switch (severity) {
                case "HIGH" -> new BigDecimal("3.00");
                case "MEDIUM" -> new BigDecimal("2.00");
                default -> new BigDecimal("1.00");
            };
            List<TrainPositionEntity> positions =
                    trainPositionRepository.findByRunIdAndTickOrderByIdAsc(run.getId(), tick);
            for (TrainPositionEntity pos : positions) {
                if (pos.getTrain().getId().equals(train.getId())) {
                    pos.setDelayMin(pos.getDelayMin().add(penalty).setScale(2, RoundingMode.HALF_UP));
                    trainPositionRepository.save(pos);
                }
            }
        }
    }

    private void syncActiveDisruptionCount(Long runId, int tick) {
        int activeCount = disruptionRepository.findByRunIdAndIsActiveTrueOrderByTickStartedAsc(runId).size();
        simulationStateRepository.findByRunIdAndTick(runId, tick).ifPresent(state -> {
            state.setActiveDisruptions(activeCount);
            simulationStateRepository.save(state);
        });
    }

    private void emitAlertIfNotDuplicate(
            SimulationRunEntity run,
            int tick,
            String disruptionType,
            String severity,
            TrainEntity train,
            StationEntity station,
            String description) {
        String alertType = switch (disruptionType) {
            case "PASSENGER_SURGE" -> "OVERCROWDING";
            default -> "BREAKDOWN";
        };
        String alertSeverity = switch (severity) {
            case "HIGH" -> "CRITICAL";
            case "MEDIUM" -> "WARNING";
            default -> "INFO";
        };
        String entityType = train != null ? "TRAIN" : (station != null ? "STATION" : "SYSTEM");
        String entityRef = train != null
                ? train.getTrainCode()
                : (station != null ? station.getStationCode() : "RUN-" + run.getId());

        if (alertRepository.existsByRunIdAndAlertTypeAndEntityRefAndAcknowledgedFalse(
                run.getId(), alertType, entityRef)) {
            return;
        }

        AlertEntity alert = new AlertEntity();
        alert.setRun(run);
        alert.setTick(tick);
        alert.setAlertType(alertType);
        alert.setSeverity(alertSeverity);
        alert.setEntityType(entityType);
        alert.setEntityRef(entityRef);
        alert.setMessage(description);
        alert.setAcknowledged(false);
        alertRepository.save(alert);
    }

    private static String normalizeEnum(String raw, Set<String> allowed, String fieldName) {
        String normalized = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
        if (!allowed.contains(normalized)) {
            throw new IllegalArgumentException(fieldName + " must be one of " + allowed);
        }
        return normalized;
    }

    private DisruptionDto toDto(DisruptionEntity d) {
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
}
