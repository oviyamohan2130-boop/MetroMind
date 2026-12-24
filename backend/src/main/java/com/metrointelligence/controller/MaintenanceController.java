package com.metrointelligence.controller;

import com.metrointelligence.dto.FailureBatchRequest;
import com.metrointelligence.dto.FailureBatchResponse;
import com.metrointelligence.dto.MaintenanceFailureBatchRequest;
import com.metrointelligence.dto.TelemetryItem;
import com.metrointelligence.service.FailureClientService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Predictive maintenance REST endpoints matching docs/API_CONTRACTS.md.
 */
@RestController
@RequestMapping("/api/maintenance")
public class MaintenanceController {

    private final FailureClientService failureClientService;

    public MaintenanceController(FailureClientService failureClientService) {
        this.failureClientService = failureClientService;
    }

    /**
     * Evaluates failure risk for a batch of train telemetry items via FastAPI, falling back
     * automatically to JAVA_FALLBACK demo heuristics when the ML model is unavailable.
     *
     * <p>Note: Until the train_telemetry JPA repository is implemented (Hour 2-6), callers must
     * supply {@code items} directly in the request body.
     */
    @PostMapping("/failure-batch")
    public ResponseEntity<FailureBatchResponse> evaluateFailureBatch(
            @Valid @RequestBody MaintenanceFailureBatchRequest request) {
        List<TelemetryItem> items = request.items();
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException(
                    "Telemetry items are required until database telemetry persistence is implemented (Hour 2-6).");
        }

        if (request.trainCodes() != null && !request.trainCodes().isEmpty()) {
            Set<String> requestedCodes = request.trainCodes().stream().collect(Collectors.toSet());
            items = items.stream()
                    .filter(item -> requestedCodes.contains(item.trainCode()))
                    .toList();
            if (items.isEmpty()) {
                throw new IllegalArgumentException("No telemetry items matched the requested trainCodes.");
            }
        }

        int tick = request.tick() != null ? request.tick() : 0;
        FailureBatchRequest batchRequest = new FailureBatchRequest(request.runId(), tick, items);
        FailureBatchResponse response = failureClientService.evaluateBatch(batchRequest);
        return ResponseEntity.ok(response);
    }
}
