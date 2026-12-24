package com.metrointelligence.controller;

import com.metrointelligence.dto.CreateDisruptionRequest;
import com.metrointelligence.dto.DisruptionDto;
import com.metrointelligence.dto.ResolveDisruptionResponse;
import com.metrointelligence.service.DisruptionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Operational disruption injection and resolution endpoints matching docs/API_CONTRACTS.md.
 */
@RestController
@RequestMapping("/api/disruptions")
public class DisruptionController {

    private final DisruptionService disruptionService;

    public DisruptionController(DisruptionService disruptionService) {
        this.disruptionService = disruptionService;
    }

    @PostMapping
    public ResponseEntity<DisruptionDto> createDisruption(
            @Valid @RequestBody CreateDisruptionRequest request) {
        DisruptionDto created = disruptionService.createDisruption(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/{id}/resolve")
    public ResponseEntity<ResolveDisruptionResponse> resolveDisruption(@PathVariable Long id) {
        return ResponseEntity.ok(disruptionService.resolveDisruption(id));
    }
}
