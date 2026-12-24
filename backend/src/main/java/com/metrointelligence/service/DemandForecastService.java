package com.metrointelligence.service;

import com.metrointelligence.dto.DemandForecastApiResponse;
import com.metrointelligence.dto.FastApiDemandForecastRequest;
import com.metrointelligence.dto.FastApiDemandForecastResponse;
import com.metrointelligence.dto.StationDemandForecastRequest;
import com.metrointelligence.entity.PassengerQueueEntity;
import com.metrointelligence.entity.SimulationRunEntity;
import com.metrointelligence.entity.StationEntity;
import com.metrointelligence.exception.ResourceNotFoundException;
import com.metrointelligence.repository.PassengerQueueRepository;
import com.metrointelligence.repository.SimulationRunRepository;
import com.metrointelligence.repository.StationRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orchestrates passenger demand forecasting using actual persisted simulation run,
 * station, and passenger_queues history, delegating inference to {@link DemandForecastClientService}.
 * Does not modify observed passenger counts or create duplicate database tables.
 */
@Service
public class DemandForecastService {

    private static final List<Integer> DEFAULT_INTERVALS = List.of(15, 30, 60);
    private static final Set<Integer> ALLOWED_INTERVALS = Set.of(15, 30, 60);

    private final SimulationRunRepository simulationRunRepository;
    private final StationRepository stationRepository;
    private final PassengerQueueRepository passengerQueueRepository;
    private final DemandForecastClientService clientService;

    public DemandForecastService(
            SimulationRunRepository simulationRunRepository,
            StationRepository stationRepository,
            PassengerQueueRepository passengerQueueRepository,
            DemandForecastClientService clientService) {
        this.simulationRunRepository = simulationRunRepository;
        this.stationRepository = stationRepository;
        this.passengerQueueRepository = passengerQueueRepository;
        this.clientService = clientService;
    }

    @Transactional(readOnly = true)
    public DemandForecastApiResponse forecastForStation(StationDemandForecastRequest request) {
        SimulationRunEntity run = simulationRunRepository.findById(request.runId())
                .orElseThrow(() -> new ResourceNotFoundException("Simulation run not found: " + request.runId()));

        String stationCode = request.stationCode().trim().toUpperCase(Locale.ROOT);
        StationEntity station = stationRepository.findByStationCode(stationCode)
                .orElseThrow(() -> new ResourceNotFoundException("Station not found: " + stationCode));

        List<Integer> intervals = validateIntervals(request.forecastIntervals());

        List<PassengerQueueEntity> history =
                passengerQueueRepository.findByRunIdAndStationIdOrderByTickAsc(run.getId(), station.getId());

        int currentTick = run.getCurrentTick();
        int waiting = 0;
        double recentArrivalRate = 0.0;
        double recentBoardingRate = 0.0;
        int recentDenied = 0;
        double previousDemand15m = 0.0;

        if (!history.isEmpty()) {
            PassengerQueueEntity latest = history.get(history.size() - 1);
            currentTick = latest.getTick();
            waiting = latest.getWaitingPassengers();

            // Average over the last up to 5 observed ticks (or all non-zero ticks available)
            List<PassengerQueueEntity> window = history.size() > 5
                    ? history.subList(history.size() - 5, history.size())
                    : history;
            List<PassengerQueueEntity> nonZeroTickWindow = window.stream()
                    .filter(q -> q.getTick() > 0)
                    .toList();
            List<PassengerQueueEntity> effective = nonZeroTickWindow.isEmpty() ? window : nonZeroTickWindow;

            recentArrivalRate = round2(effective.stream()
                    .mapToInt(PassengerQueueEntity::getArrivedThisTick)
                    .average().orElse(0.0));
            recentBoardingRate = round2(effective.stream()
                    .mapToInt(PassengerQueueEntity::getBoardedThisTick)
                    .average().orElse(0.0));
            recentDenied = effective.stream()
                    .mapToInt(PassengerQueueEntity::getDeniedBoardings)
                    .sum();

            List<PassengerQueueEntity> last15 = history.size() > 15
                    ? history.subList(history.size() - 15, history.size())
                    : history;
            double sumLast15 = last15.stream().mapToInt(PassengerQueueEntity::getArrivedThisTick).sum();
            previousDemand15m = last15.size() >= 15 ? sumLast15 : recentArrivalRate * 15.0;
        }

        int hourOfDay = request.hourOfDay() != null
                ? request.hourOfDay()
                : parseHour(run.getSimClockTime());
        int dayOfWeek = request.dayOfWeek() != null ? request.dayOfWeek() : 1; // Default weekday (Tue)

        FastApiDemandForecastRequest mlRequest = new FastApiDemandForecastRequest(
                run.getId(),
                station.getStationCode(),
                run.getScenario(),
                waiting,
                recentArrivalRate,
                recentBoardingRate,
                recentDenied,
                hourOfDay,
                dayOfWeek,
                round2(previousDemand15m),
                intervals
        );

        FastApiDemandForecastResponse mlResponse = clientService.forecast(
                mlRequest, station.getBaseArrivalRate().doubleValue());

        return new DemandForecastApiResponse(
                run.getId(),
                currentTick,
                station.getStationCode(),
                station.getName(),
                run.getScenario(),
                waiting,
                recentArrivalRate,
                "FORECAST_SEPARATE_FROM_OBSERVED",
                mlResponse.modelSource(),
                mlResponse.modelVersion(),
                mlResponse.evaluationMetrics(),
                mlResponse.forecasts()
        );
    }

    private List<Integer> validateIntervals(List<Integer> raw) {
        if (raw == null || raw.isEmpty()) {
            return DEFAULT_INTERVALS;
        }
        for (Integer interval : raw) {
            if (interval == null || !ALLOWED_INTERVALS.contains(interval)) {
                throw new IllegalArgumentException("forecastIntervals entries must be 15, 30, or 60 minutes.");
            }
        }
        return raw;
    }

    private int parseHour(String simClockTime) {
        if (simClockTime == null || simClockTime.length() < 2) {
            return 8;
        }
        try {
            int hour = Integer.parseInt(simClockTime.substring(0, 2));
            return Math.max(0, Math.min(23, hour));
        } catch (NumberFormatException ex) {
            return 8;
        }
    }

    private static double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
