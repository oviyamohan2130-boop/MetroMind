package com.metrointelligence.controller;

import com.metrointelligence.dto.ActualKpiComparisonResponse;
import com.metrointelligence.dto.OptimizationApplyRequest;
import com.metrointelligence.dto.OptimizationApplyResponse;
import com.metrointelligence.dto.OptimizationPreviewRequest;
import com.metrointelligence.dto.OptimizationPreviewResponse;
import com.metrointelligence.service.OptimizationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Deterministic headway and standby dispatch optimization endpoints matching docs/API_CONTRACTS.md.
 */
@RestController
@RequestMapping("/api/optimization")
public class OptimizationController {

    private final OptimizationService optimizationService;

    public OptimizationController(OptimizationService optimizationService) {
        this.optimizationService = optimizationService;
    }

    @PostMapping("/preview")
    public ResponseEntity<OptimizationPreviewResponse> preview(
            @Valid @RequestBody OptimizationPreviewRequest request) {
        return ResponseEntity.ok(optimizationService.preview(request));
    }

    @PostMapping("/apply")
    public ResponseEntity<OptimizationApplyResponse> apply(
            @Valid @RequestBody OptimizationApplyRequest request) {
        return ResponseEntity.ok(optimizationService.apply(request));
    }

    @GetMapping("/{optimizationId}/comparison")
    public ResponseEntity<ActualKpiComparisonResponse> getComparison(
            @PathVariable Long optimizationId,
            @RequestParam(required = false) Integer afterTick) {
        return ResponseEntity.ok(optimizationService.compareActualKpis(optimizationId, afterTick));
    }
}
