package com.metrointelligence.service;

import com.metrointelligence.dto.AlertDto;
import com.metrointelligence.dto.AlertsResponse;
import com.metrointelligence.entity.AlertEntity;
import com.metrointelligence.exception.ResourceNotFoundException;
import com.metrointelligence.repository.AlertRepository;
import com.metrointelligence.repository.SimulationRunRepository;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Retrieves persisted alerts from MySQL with deterministic ordering and optional filtering.
 */
@Service
public class AlertService {

    private static final Set<String> VALID_SEVERITIES = Set.of("INFO", "WARNING", "CRITICAL");
    private static final Set<String> VALID_TYPES = Set.of(
            "PREDICTIVE_FAILURE", "OVERCROWDING", "BREAKDOWN", "OPTIMIZATION_APPLIED");

    private final AlertRepository alertRepository;
    private final SimulationRunRepository simulationRunRepository;

    public AlertService(
            AlertRepository alertRepository,
            SimulationRunRepository simulationRunRepository) {
        this.alertRepository = alertRepository;
        this.simulationRunRepository = simulationRunRepository;
    }

    @Transactional(readOnly = true)
    public AlertsResponse getAlerts(
            Long runId,
            Boolean acknowledged,
            String severity,
            String alertType) {
        if (!simulationRunRepository.existsById(runId)) {
            throw new ResourceNotFoundException("Simulation run not found: " + runId);
        }

        String normalizedSeverity = normalizeOptional(severity, VALID_SEVERITIES, "severity");
        String normalizedType = normalizeOptional(alertType, VALID_TYPES, "alertType");

        List<AlertEntity> base = (acknowledged != null)
                ? alertRepository.findByRunIdAndAcknowledgedOrderByTickDescIdDesc(runId, acknowledged)
                : alertRepository.findByRunIdOrderByTickDescIdDesc(runId);

        List<AlertDto> filtered = base.stream()
                .filter(a -> normalizedSeverity == null || normalizedSeverity.equals(a.getSeverity()))
                .filter(a -> normalizedType == null || normalizedType.equals(a.getAlertType()))
                .map(this::toDto)
                .toList();

        return new AlertsResponse(runId, filtered.size(), filtered);
    }

    private static String normalizeOptional(String raw, Set<String> allowed, String fieldName) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if (!allowed.contains(normalized)) {
            throw new IllegalArgumentException(fieldName + " must be one of " + allowed);
        }
        return normalized;
    }

    private AlertDto toDto(AlertEntity a) {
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
}
