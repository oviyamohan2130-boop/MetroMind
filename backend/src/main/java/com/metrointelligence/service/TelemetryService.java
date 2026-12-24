package com.metrointelligence.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.metrointelligence.dto.FailureBatchRequest;
import com.metrointelligence.dto.FailureBatchResponse;
import com.metrointelligence.dto.RiskLevel;
import com.metrointelligence.dto.TelemetryItem;
import com.metrointelligence.dto.TrainPrediction;
import com.metrointelligence.entity.AlertEntity;
import com.metrointelligence.entity.FailurePredictionEntity;
import com.metrointelligence.entity.SimulationRunEntity;
import com.metrointelligence.entity.TrainEntity;
import com.metrointelligence.entity.TrainPositionEntity;
import com.metrointelligence.entity.TrainTelemetryEntity;
import com.metrointelligence.repository.AlertRepository;
import com.metrointelligence.repository.FailurePredictionRepository;
import com.metrointelligence.repository.TrainTelemetryRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Generates deterministic telemetry for active trains matching the six AI model features,
 * delegates failure risk scoring to the existing {@link FailureClientService}, persists
 * telemetry and failure prediction records, and raises HIGH-risk alerts.
 */
@Service
public class TelemetryService {

    private final FailureClientService failureClientService;
    private final TrainTelemetryRepository trainTelemetryRepository;
    private final FailurePredictionRepository failurePredictionRepository;
    private final AlertRepository alertRepository;
    private final ObjectMapper objectMapper;

    public TelemetryService(
            FailureClientService failureClientService,
            TrainTelemetryRepository trainTelemetryRepository,
            FailurePredictionRepository failurePredictionRepository,
            AlertRepository alertRepository,
            ObjectMapper objectMapper) {
        this.failureClientService = failureClientService;
        this.trainTelemetryRepository = trainTelemetryRepository;
        this.failurePredictionRepository = failurePredictionRepository;
        this.alertRepository = alertRepository;
        this.objectMapper = objectMapper;
    }

    public record TelemetryTickResult(
            String modelSource,
            Map<Long, FailurePredictionEntity> predictionsByTrainId,
            int highRiskCount,
            int newAlertsCount
    ) {
    }

    public TelemetryTickResult generateEvaluateAndPersist(
            SimulationRunEntity run,
            int tick,
            List<TrainPositionEntity> positions) {

        List<TrainTelemetryEntity> telemetryEntities = new ArrayList<>();
        List<TelemetryItem> items = new ArrayList<>();
        Map<String, TrainEntity> trainByCode = new HashMap<>();

        for (TrainPositionEntity pos : positions) {
            TrainEntity train = pos.getTrain();
            if (Boolean.TRUE.equals(train.getIsStandby())) {
                continue;
            }

            TelemetryItem item = buildDeterministicTelemetry(run.getScenario(), tick, pos);
            items.add(item);
            trainByCode.put(train.getTrainCode(), train);

            TrainTelemetryEntity entity = new TrainTelemetryEntity();
            entity.setRun(run);
            entity.setTrain(train);
            entity.setTick(tick);
            entity.setMotorTempC(bd(item.motorTempC(), 2));
            entity.setBrakePressureBar(bd(item.brakePressureBar(), 2));
            entity.setVibrationMmS(bd(item.vibrationMmS(), 2));
            entity.setDoorFaultCount(item.doorFaultCount());
            entity.setMileageKm(bd(item.mileageKm(), 2));
            entity.setHoursSinceMaintenance(bd(item.hoursSinceMaintenance(), 2));
            telemetryEntities.add(entity);
        }

        if (items.isEmpty()) {
            return new TelemetryTickResult(FailureClientService.FALLBACK_MODEL_SOURCE, Map.of(), 0, 0);
        }

        List<TrainTelemetryEntity> savedTelemetry = trainTelemetryRepository.saveAll(telemetryEntities);
        Map<String, TrainTelemetryEntity> telemetryByCode = new HashMap<>();
        for (TrainTelemetryEntity te : savedTelemetry) {
            telemetryByCode.put(te.getTrain().getTrainCode(), te);
        }

        // Reuse existing FailureClientService (FastAPI + JAVA_FALLBACK)
        FailureBatchRequest batchRequest = new FailureBatchRequest(run.getId(), tick, items);
        FailureBatchResponse batchResponse = failureClientService.evaluateBatch(batchRequest);

        List<FailurePredictionEntity> predictionEntities = new ArrayList<>();
        int highRiskCount = 0;
        int newAlerts = 0;

        for (TrainPrediction pred : batchResponse.predictions()) {
            TrainEntity train = trainByCode.get(pred.trainCode());
            TrainTelemetryEntity telemetry = telemetryByCode.get(pred.trainCode());
            if (train == null || telemetry == null) {
                continue;
            }

            FailurePredictionEntity fp = new FailurePredictionEntity();
            fp.setRun(run);
            fp.setTrain(train);
            fp.setTelemetry(telemetry);
            fp.setTick(tick);
            fp.setFailureProbability(bd(pred.failureProbability(), 4));
            fp.setRiskLevel(pred.riskLevel().name());
            fp.setModelSource(batchResponse.modelSource());
            fp.setModelVersion(batchResponse.modelVersion());
            fp.setTopFactorsJson(toJson(pred.topFactors()));
            predictionEntities.add(fp);

            if (pred.riskLevel() == RiskLevel.HIGH) {
                highRiskCount++;
                if (!alertRepository.existsByRunIdAndAlertTypeAndEntityRefAndAcknowledgedFalse(
                        run.getId(), "PREDICTIVE_FAILURE", pred.trainCode())) {
                    AlertEntity alert = new AlertEntity();
                    alert.setRun(run);
                    alert.setTick(tick);
                    alert.setAlertType("PREDICTIVE_FAILURE");
                    alert.setSeverity("CRITICAL");
                    alert.setEntityType("TRAIN");
                    alert.setEntityRef(pred.trainCode());
                    alert.setMessage(String.format(
                            "Train %s predicted failure risk %.1f%% (%s via %s).",
                            pred.trainCode(),
                            pred.failureProbability() * 100.0,
                            pred.riskLevel(),
                            batchResponse.modelSource()));
                    alert.setAcknowledged(false);
                    alertRepository.save(alert);
                    newAlerts++;
                }
            }
        }

        List<FailurePredictionEntity> savedPredictions = failurePredictionRepository.saveAll(predictionEntities);
        Map<Long, FailurePredictionEntity> byTrainId = new HashMap<>();
        for (FailurePredictionEntity fp : savedPredictions) {
            byTrainId.put(fp.getTrain().getId(), fp);
        }

        return new TelemetryTickResult(batchResponse.modelSource(), byTrainId, highRiskCount, newAlerts);
    }

    /**
     * Generates deterministic synthetic telemetry matching the 6 ordered AI model features.
     * Degrades train B-02 noticeably under BREAKDOWN so predictive alerts and risk scoring trigger cleanly.
     */
    TelemetryItem buildDeterministicTelemetry(String scenario, int tick, TrainPositionEntity pos) {
        TrainEntity train = pos.getTrain();
        long seedIndex = train.getId() % 5; // deterministic per-train baseline offset (0..4)
        double loadRatio = Math.max(0.0, Math.min(1.0, pos.getLoadFactorPct().doubleValue() / 100.0));
        boolean isFaultedTrain = "DISABLED".equals(pos.getStatus())
                || ("BREAKDOWN".equals(scenario) && "B-02".equals(train.getTrainCode()));

        double motorTempC = 64.0 + (seedIndex * 1.8) + (loadRatio * 7.5) + (tick * 0.15);
        double brakePressureBar = 7.5 - (seedIndex * 0.12) - (loadRatio * 0.3) - (tick * 0.008);
        double vibrationMmS = 1.7 + (seedIndex * 0.28) + (loadRatio * 0.8) + (tick * 0.02);
        int doorFaultCount = (seedIndex >= 3 && tick >= 10) ? 1 : 0;
        double mileageKm = train.getBaseMileageKm().doubleValue() + 14000.0 + (seedIndex * 4200.0) + (tick * 1.2);
        double hoursSinceMaint = train.getBaseHoursSinceMaint().doubleValue() + 75.0 + (seedIndex * 28.0) + (tick / 60.0);

        if ("PEAK_HOUR".equals(scenario)) {
            motorTempC += 4.5;
            vibrationMmS += 0.6;
        }

        if (isFaultedTrain) {
            motorTempC = 97.5 + Math.min(6.0, tick * 0.1);
            brakePressureBar = 4.9;
            vibrationMmS = 8.1;
            doorFaultCount = 4;
            hoursSinceMaint = Math.max(hoursSinceMaint, 340.0);
        }

        return new TelemetryItem(
                train.getTrainCode(),
                round2(clamp(motorTempC, 45.0, 118.0)),
                round2(clamp(brakePressureBar, 3.8, 8.8)),
                round2(clamp(vibrationMmS, 0.5, 10.5)),
                Math.max(0, doorFaultCount),
                round2(Math.max(0.0, mileageKm)),
                round2(Math.max(0.0, hoursSinceMaint))
        );
    }

    private String toJson(List<String> factors) {
        try {
            return objectMapper.writeValueAsString(factors != null ? factors : List.of());
        } catch (JsonProcessingException ex) {
            return "[]";
        }
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static BigDecimal bd(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
    }
}
