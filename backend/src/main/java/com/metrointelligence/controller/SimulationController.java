package com.metrointelligence.controller;

import com.metrointelligence.dto.CreateRunRequest;
import com.metrointelligence.dto.ScenarioRequest;
import com.metrointelligence.dto.ScenarioResponse;
import com.metrointelligence.dto.SimulationRunResponse;
import com.metrointelligence.dto.SimulationStateResponse;
import com.metrointelligence.dto.TickRequest;
import com.metrointelligence.dto.TickResponse;
import com.metrointelligence.service.SimulationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for the deterministic metro simulation engine.
 * Supports both /api/simulation/{runId}/... (Step 2 specification) and
 * /api/simulation/runs/{runId}/... (docs/API_CONTRACTS.md & React client) seamlessly.
 */
@RestController
@RequestMapping("/api/simulation")
public class SimulationController {

    private final SimulationService simulationService;

    public SimulationController(SimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @PostMapping("/runs")
    public ResponseEntity<SimulationRunResponse> createRun(
            @Valid @RequestBody(required = false) CreateRunRequest request) {
        SimulationRunResponse created = simulationService.createRun(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping({"/{runId}/tick", "/runs/{runId}/tick"})
    public ResponseEntity<TickResponse> tick(
            @PathVariable Long runId,
            @Valid @RequestBody(required = false) TickRequest request) {
        int steps = (request != null && request.steps() != null) ? request.steps() : 1;
        return ResponseEntity.ok(simulationService.advanceTicks(runId, steps));
    }

    @PostMapping({"/{runId}/advance", "/runs/{runId}/advance"})
    public ResponseEntity<TickResponse> advance(
            @PathVariable Long runId,
            @RequestParam(name = "steps", required = false) Integer querySteps,
            @Valid @RequestBody(required = false) TickRequest request) {
        int steps = 1;
        if (request != null && request.steps() != null) {
            steps = request.steps();
        } else if (querySteps != null) {
            steps = querySteps;
        }
        return ResponseEntity.ok(simulationService.advanceTicks(runId, steps));
    }

    @GetMapping({"/{runId}/state", "/runs/{runId}/state"})
    public ResponseEntity<SimulationStateResponse> getState(@PathVariable Long runId) {
        return ResponseEntity.ok(simulationService.getSimulationState(runId));
    }

    @PostMapping({"/{runId}/pause", "/runs/{runId}/pause"})
    public ResponseEntity<SimulationRunResponse> pause(@PathVariable Long runId) {
        return ResponseEntity.ok(simulationService.pauseRun(runId));
    }

    @PostMapping({"/{runId}/resume", "/runs/{runId}/resume"})
    public ResponseEntity<SimulationRunResponse> resume(@PathVariable Long runId) {
        return ResponseEntity.ok(simulationService.resumeRun(runId));
    }

    @PostMapping({"/{runId}/scenario", "/runs/{runId}/scenario"})
    public ResponseEntity<ScenarioResponse> switchScenario(
            @PathVariable Long runId,
            @Valid @RequestBody ScenarioRequest request) {
        return ResponseEntity.ok(simulationService.changeScenario(runId, request.scenario()));
    }
}
