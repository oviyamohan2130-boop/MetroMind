package com.metrointelligence.service;

import com.metrointelligence.entity.AlertEntity;
import com.metrointelligence.entity.PassengerEventEntity;
import com.metrointelligence.entity.PassengerQueueEntity;
import com.metrointelligence.entity.SimulationRunEntity;
import com.metrointelligence.entity.StationEntity;
import com.metrointelligence.entity.TrainPositionEntity;
import com.metrointelligence.repository.AlertRepository;
import com.metrointelligence.repository.PassengerEventRepository;
import com.metrointelligence.repository.PassengerQueueRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Deterministic tick-based passenger flow engine.
 * Computes station arrivals (reproducible seeded variation), alighting/boarding respecting
 * train capacity, denied boardings, crowding percentages, wait-time estimates, passenger events,
 * and overcrowding alerts.
 */
@Service
public class PassengerFlowService {

    private static final double CROWDING_ALERT_THRESHOLD_PCT = 80.0;
    private static final Set<String> HUB_STATIONS = Set.of("BL-02", "BL-03", "RD-03");

    private final PassengerQueueRepository passengerQueueRepository;
    private final PassengerEventRepository passengerEventRepository;
    private final AlertRepository alertRepository;

    public PassengerFlowService(
            PassengerQueueRepository passengerQueueRepository,
            PassengerEventRepository passengerEventRepository,
            AlertRepository alertRepository) {
        this.passengerQueueRepository = passengerQueueRepository;
        this.passengerEventRepository = passengerEventRepository;
        this.alertRepository = alertRepository;
    }

    public record FlowTickResult(
            List<PassengerQueueEntity> queues,
            int deniedBoardingsTick,
            int newAlertsCount
    ) {
    }

    /**
     * Initializes tick 0 empty passenger queues for every station in the network.
     */
    public List<PassengerQueueEntity> initializeQueues(
            SimulationRunEntity run,
            List<StationEntity> stations) {
        List<PassengerQueueEntity> initialQueues = new ArrayList<>();
        for (StationEntity station : stations) {
            PassengerQueueEntity queue = new PassengerQueueEntity();
            queue.setRun(run);
            queue.setStation(station);
            queue.setTick(0);
            queue.setWaitingPassengers(0);
            queue.setArrivedThisTick(0);
            queue.setBoardedThisTick(0);
            queue.setAlightedThisTick(0);
            queue.setDeniedBoardings(0);
            queue.setCrowdingPct(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            queue.setAvgWaitMin(lineHeadwayFor(run, station).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP));
            initialQueues.add(queue);
        }
        return passengerQueueRepository.saveAll(initialQueues);
    }

    /**
     * Processes one deterministic simulation tick of arrivals, alighting, boarding, and alerts.
     */
    public FlowTickResult processTick(
            SimulationRunEntity run,
            int tick,
            List<StationEntity> stations,
            List<PassengerQueueEntity> previousQueues,
            List<TrainPositionEntity> trainPositions) {

        Map<Long, Integer> previousWaitingByStation = new HashMap<>();
        for (PassengerQueueEntity pq : previousQueues) {
            previousWaitingByStation.put(pq.getStation().getId(), pq.getWaitingPassengers());
        }

        // Group trains currently boarding at each station
        Map<Long, List<TrainPositionEntity>> boardingByStation = new HashMap<>();
        for (TrainPositionEntity pos : trainPositions) {
            if ("BOARDING".equals(pos.getStatus()) && pos.getDwellRemainingTicks() == 1) {
                boardingByStation
                        .computeIfAbsent(pos.getCurrentStation().getId(), k -> new ArrayList<>())
                        .add(pos);
            }
        }

        List<PassengerQueueEntity> newQueues = new ArrayList<>(stations.size());
        List<PassengerEventEntity> events = new ArrayList<>();
        int totalDeniedThisTick = 0;
        int newAlerts = 0;

        for (StationEntity station : stations) {
            int previousWaiting = previousWaitingByStation.getOrDefault(station.getId(), 0);
            int arrived = computeDeterministicArrivals(tick, run.getScenario(), station);
            int waiting = previousWaiting + arrived;

            if (arrived > 0) {
                events.add(buildEvent(run, station, null, tick, "ARRIVAL", arrived));
            }

            int boardedTotal = 0;
            int alightedTotal = 0;
            int deniedTotal = 0;

            List<TrainPositionEntity> arrivingTrains = boardingByStation.getOrDefault(station.getId(), List.of());
            for (TrainPositionEntity pos : arrivingTrains) {
                int onboard = pos.getOnboardPassengers();
                boolean isTerminal = station.getSequenceOrder() == 1 || station.getSequenceOrder() == 6;
                double alightRatio = isTerminal ? 0.65 : (Boolean.TRUE.equals(station.getIsInterchange()) ? 0.35 : 0.25);
                int alighted = (int) Math.round(onboard * alightRatio);
                onboard = Math.max(0, onboard - alighted);
                alightedTotal += alighted;

                if (alighted > 0) {
                    events.add(buildEvent(run, station, pos.getTrain(), tick, "ALIGHTING", alighted));
                }

                int capacity = pos.getTrain().getCapacity();
                int availableSeats = Math.max(0, capacity - onboard);
                int boarded = Math.min(waiting, availableSeats);
                int denied = (availableSeats < waiting) ? (waiting - boarded) : 0;

                onboard += boarded;
                waiting -= boarded;
                boardedTotal += boarded;
                deniedTotal += denied;

                pos.setOnboardPassengers(onboard);
                double loadPct = capacity > 0 ? (onboard * 100.0) / capacity : 0.0;
                pos.setLoadFactorPct(bd2(loadPct));

                if (boarded > 0) {
                    events.add(buildEvent(run, station, pos.getTrain(), tick, "BOARDING", boarded));
                }
                if (denied > 0) {
                    events.add(buildEvent(run, station, pos.getTrain(), tick, "DENIED_BOARDING", denied));
                }
            }

            double crowdingPct = station.getPlatformCapacity() > 0
                    ? (waiting * 100.0) / station.getPlatformCapacity()
                    : 0.0;

            double headwayMin = lineHeadwayFor(run, station).doubleValue();
            int demandDenominator = Math.max(1, waiting + boardedTotal);
            double avgWaitMin = (headwayMin / 2.0) + ((double) deniedTotal / demandDenominator) * headwayMin;

            PassengerQueueEntity queue = new PassengerQueueEntity();
            queue.setRun(run);
            queue.setStation(station);
            queue.setTick(tick);
            queue.setWaitingPassengers(waiting);
            queue.setArrivedThisTick(arrived);
            queue.setBoardedThisTick(boardedTotal);
            queue.setAlightedThisTick(alightedTotal);
            queue.setDeniedBoardings(deniedTotal);
            queue.setCrowdingPct(bd2(crowdingPct));
            queue.setAvgWaitMin(bd2(avgWaitMin));
            newQueues.add(queue);

            totalDeniedThisTick += deniedTotal;

            if (crowdingPct >= CROWDING_ALERT_THRESHOLD_PCT
                    && !alertRepository.existsByRunIdAndAlertTypeAndEntityRefAndAcknowledgedFalse(
                            run.getId(), "OVERCROWDING", station.getStationCode())) {
                AlertEntity alert = new AlertEntity();
                alert.setRun(run);
                alert.setTick(tick);
                alert.setAlertType("OVERCROWDING");
                alert.setSeverity("WARNING");
                alert.setEntityType("STATION");
                alert.setEntityRef(station.getStationCode());
                alert.setMessage(String.format(
                        "%s crowding reached %.1f%% (%d/%d waiting).",
                        station.getName(), crowdingPct, waiting, station.getPlatformCapacity()));
                alert.setAcknowledged(false);
                alertRepository.save(alert);
                newAlerts++;
            }
        }

        List<PassengerQueueEntity> savedQueues = passengerQueueRepository.saveAll(newQueues);
        if (!events.isEmpty()) {
            passengerEventRepository.saveAll(events);
        }

        return new FlowTickResult(savedQueues, totalDeniedThisTick, newAlerts);
    }

    /**
     * Reproducible arrivals based on base_arrival_rate, scenario multiplier, and a deterministic
     * seeded jitter independent of runId so identical scenarios repeat identically across runs.
     */
    int computeDeterministicArrivals(int tick, String scenario, StationEntity station) {
        double baseRate = station.getBaseArrivalRate().doubleValue();
        double multiplier = scenarioMultiplier(scenario, station.getStationCode());
        long seed = tick * 1009L + station.getId() * 97L + scenario.hashCode();
        Random rng = new Random(seed);
        double factor = 0.85 + rng.nextDouble() * 0.30; // deterministic [0.85, 1.15]
        return Math.max(1, (int) Math.round(baseRate * multiplier * factor));
    }

    private static double scenarioMultiplier(String scenario, String stationCode) {
        return switch (scenario) {
            case "PEAK_HOUR" -> HUB_STATIONS.contains(stationCode) ? 2.6 : 2.2;
            case "BREAKDOWN" -> HUB_STATIONS.contains(stationCode) ? 1.5 : 1.2;
            default -> 1.0;
        };
    }

    private static BigDecimal lineHeadwayFor(SimulationRunEntity run, StationEntity station) {
        return "BLUE".equals(station.getLine().getCode())
                ? run.getBlueHeadwayMin()
                : run.getRedHeadwayMin();
    }

    private static PassengerEventEntity buildEvent(
            SimulationRunEntity run,
            StationEntity station,
            com.metrointelligence.entity.TrainEntity train,
            int tick,
            String eventType,
            int count) {
        PassengerEventEntity event = new PassengerEventEntity();
        event.setRun(run);
        event.setStation(station);
        event.setTrain(train);
        event.setTick(tick);
        event.setEventType(eventType);
        event.setPassengerCount(count);
        return event;
    }

    private static BigDecimal bd2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
