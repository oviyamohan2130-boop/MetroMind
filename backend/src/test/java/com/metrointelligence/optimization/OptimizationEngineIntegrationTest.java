package com.metrointelligence.optimization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.metrointelligence.dto.CreateRunRequest;
import com.metrointelligence.entity.OptimizationResultEntity;
import com.metrointelligence.entity.TrainPositionEntity;
import com.metrointelligence.repository.AlertRepository;
import com.metrointelligence.repository.OptimizationResultRepository;
import com.metrointelligence.repository.SimulationRunRepository;
import com.metrointelligence.repository.SimulationStateRepository;
import com.metrointelligence.repository.TrainPositionRepository;
import com.metrointelligence.service.SimulationService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OptimizationEngineIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private SimulationService simulationService;
    @Autowired private OptimizationResultRepository optimizationRepo;
    @Autowired private SimulationRunRepository runRepo;
    @Autowired private SimulationStateRepository stateRepo;
    @Autowired private TrainPositionRepository posRepo;
    @Autowired private AlertRepository alertRepo;

    @Test
    void previewWorksForNormalPeakHourAndBreakdownScenariosWithExactMath() throws Exception {
        // 1. Normal demand
        long normalRun = simulationService.createRun(
                new CreateRunRequest("Opt Normal", "NORMAL", "08:00")).runId();
        simulationService.advanceTicks(normalRun, 3);

        MvcResult normalRes = mockMvc.perform(post("/api/optimization/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"runId": %d, "lineCode": "BLUE", "horizonTicks": 30, "targetLoadFactor": 0.80}
                                """.formatted(normalRun)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PREVIEW"))
                .andExpect(jsonPath("$.lineCode").value("BLUE"))
                .andExpect(jsonPath("$.baselineKpis.metricType").value("PROJECTED_LOOKAHEAD"))
                .andExpect(jsonPath("$.projectedOptimizedKpis.metricType").value("PROJECTED_LOOKAHEAD"))
                .andExpect(jsonPath("$.availableStandbyTrains").value(1))
                .andExpect(jsonPath("$.candidateCount").value(15)) // k=0: 7.5..10.0 (6) + k=1: 6.0..10.0 (9)
                .andExpect(jsonPath("$.stateVersion").isString())
                .andReturn();

        JsonNode normalJson = objectMapper.readTree(normalRes.getResponse().getContentAsString());
        verifyObjectiveFormula(normalJson.get("baselineKpis"), 0, normalJson.get("formulaBreakdown"));
        verifyObjectiveFormula(
                normalJson.get("projectedOptimizedKpis"),
                normalJson.get("standbyTrainsToDeploy").asInt(),
                normalJson.get("formulaBreakdown"));

        // Verify headway bounds (min 2.0, max 10.0, 0.5 step)
        double recH = normalJson.get("recommendedHeadwayMin").asDouble();
        assertThat(recH).isBetween(2.0, 10.0);
        assertThat((recH * 2.0) % 1.0).isCloseTo(0.0, within(1e-6));

        // 2. Peak-hour demand
        long peakRun = simulationService.createRun(
                new CreateRunRequest("Opt Peak", "PEAK_HOUR", "08:00")).runId();
        simulationService.advanceTicks(peakRun, 4);

        MvcResult peakRes = mockMvc.perform(post("/api/optimization/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"runId": %d, "lineCode": "BLUE", "horizonTicks": 30, "targetLoadFactor": 0.80}
                                """.formatted(peakRun)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.triggerReason").value("PEAK_CROWDING"))
                .andExpect(jsonPath("$.baselineFeasible").value(false))
                .andExpect(jsonPath("$.baselineFeasibilityReason").value(org.hamcrest.Matchers.containsString("INFEASIBLE")))
                .andExpect(jsonPath("$.feasibilityStatus").value("FEASIBLE_CAPACITY_SHORTAGE"))
                .andExpect(jsonPath("$.capacityShortage").value(true))
                .andExpect(jsonPath("$.additionalTrainsNeeded").value(org.hamcrest.Matchers.greaterThan(0)))
                .andExpect(jsonPath("$.standbyTrainsToDeploy").value(1))
                .andExpect(jsonPath("$.recommendedHeadwayMin").value(6.0))
                .andReturn();

        System.out.println("SAMPLE_OPT_PREVIEW=" + peakRes.getResponse().getContentAsString());

        // 3. Breakdown scenario
        long breakdownRun = simulationService.createRun(
                new CreateRunRequest("Opt Breakdown", "BREAKDOWN", "08:00")).runId();
        simulationService.advanceTicks(breakdownRun, 2);

        mockMvc.perform(post("/api/optimization/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"runId": %d, "lineCode": "BLUE", "horizonTicks": 30, "targetLoadFactor": 0.80}
                                """.formatted(breakdownRun)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.triggerReason").value("TRAIN_BREAKDOWN"))
                .andExpect(jsonPath("$.formulaBreakdown.healthyActiveTrains").value(4))
                .andExpect(jsonPath("$.standbyTrainsToDeploy").value(1))
                .andExpect(jsonPath("$.recommendedHeadwayMin").value(7.5)); // 36 / (4+1) = 7.2 -> next 0.5 step = 7.5
    }

    @Test
    void handlesZeroStandbyTrainsAndInvalidInputs() throws Exception {
        long runId = simulationService.createRun(
                new CreateRunRequest("Zero Standby Test", "NORMAL", "08:00")).runId();

        // Mark BLUE standby train SP-01 as MAINTENANCE so 0 standby trains remain
        List<TrainPositionEntity> positions = posRepo.findByRunIdAndTickOrderByIdAsc(runId, 0);
        TrainPositionEntity sp01 = positions.stream()
                .filter(p -> p.getTrain().getId().equals(6L))
                .findFirst().orElseThrow();
        sp01.setStatus("MAINTENANCE");
        posRepo.save(sp01);

        mockMvc.perform(post("/api/optimization/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"runId": %d, "lineCode": "BLUE"}
                                """.formatted(runId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableStandbyTrains").value(0))
                .andExpect(jsonPath("$.standbyTrainsToDeploy").value(0))
                .andExpect(jsonPath("$.candidateCount").value(6)); // k=0 only: 7.5..10.0

        // Invalid run ID -> 404
        mockMvc.perform(post("/api/optimization/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": 999999, \"lineCode\": \"BLUE\"}"))
                .andExpect(status().isNotFound());

        // Invalid lineCode -> 400
        mockMvc.perform(post("/api/optimization/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": %d, \"lineCode\": \"GREEN\"}".formatted(runId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void previewIsDeterministicAndApplyUpdatesStateWhileRejectingStalePreviews() throws Exception {
        long runId = simulationService.createRun(
                new CreateRunRequest("Opt Apply Test", "PEAK_HOUR", "08:00")).runId();
        simulationService.advanceTicks(runId, 3);

        // Two identical previews must produce identical deterministic math & stateVersion
        MvcResult p1 = mockMvc.perform(post("/api/optimization/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": %d, \"lineCode\": \"BLUE\"}".formatted(runId)))
                .andExpect(status().isOk())
                .andReturn();
        MvcResult p2 = mockMvc.perform(post("/api/optimization/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": %d, \"lineCode\": \"BLUE\"}".formatted(runId)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode j1 = objectMapper.readTree(p1.getResponse().getContentAsString());
        JsonNode j2 = objectMapper.readTree(p2.getResponse().getContentAsString());
        assertThat(j1.get("recommendedHeadwayMin")).isEqualTo(j2.get("recommendedHeadwayMin"));
        assertThat(j1.get("standbyTrainsToDeploy")).isEqualTo(j2.get("standbyTrainsToDeploy"));
        assertThat(j1.get("objectiveScore")).isEqualTo(j2.get("objectiveScore"));
        assertThat(j1.get("baselineKpis")).isEqualTo(j2.get("baselineKpis"));
        assertThat(j1.get("projectedOptimizedKpis")).isEqualTo(j2.get("projectedOptimizedKpis"));
        assertThat(j1.get("stateVersion")).isEqualTo(j2.get("stateVersion"));

        long optId1 = j1.get("optimizationId").asLong();
        long optId2 = j2.get("optimizationId").asLong();
        String version = j1.get("stateVersion").asText();

        // Wrong explicit stateVersion -> 409 Conflict
        mockMvc.perform(post("/api/optimization/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"runId": %d, "optimizationId": %d, "stateVersion": "stale-version"}
                                """.formatted(runId, optId1)))
                .andExpect(status().isConflict());

        // Apply valid preview optId1
        MvcResult applyRes = mockMvc.perform(post("/api/optimization/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"runId": %d, "optimizationId": %d, "stateVersion": "%s"}
                                """.formatted(runId, optId1, version)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.optimizationId").value(optId1))
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andExpect(jsonPath("$.appliedHeadwayMin").value(j1.get("recommendedHeadwayMin").asDouble()))
                .andExpect(jsonPath("$.standbyTrainsDeployed").value(1))
                .andExpect(jsonPath("$.deployedStandbyTrains[0]").value("SP-01"))
                .andExpect(jsonPath("$.metricBasis").value("ACTUAL_SNAPSHOT_AT_APPLY_NOT_30MIN_PROJECTION"))
                .andExpect(jsonPath("$.appliedAt").isString())
                .andReturn();

        System.out.println("SAMPLE_OPT_APPLY=" + applyRes.getResponse().getContentAsString());

        // Verify persistence
        OptimizationResultEntity persisted = optimizationRepo.findById(optId1).orElseThrow();
        assertThat(persisted.getStatus()).isEqualTo("APPLIED");
        assertThat(persisted.getAppliedAt()).isNotNull();
        assertThat(stateRepo.findByRunIdAndTick(runId, 3).orElseThrow().getOptimizationApplied()).isTrue();
        assertThat(runRepo.findById(runId).orElseThrow().getBlueHeadwayMin().doubleValue())
                .isEqualTo(j1.get("recommendedHeadwayMin").asDouble());
        assertThat(alertRepo.findByRunIdOrderByTickDescIdDesc(runId))
                .anyMatch(a -> "OPTIMIZATION_APPLIED".equals(a.getAlertType()));

        // Double-applying optId1 -> 409 Conflict
        mockMvc.perform(post("/api/optimization/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": %d, \"optimizationId\": %d}".formatted(runId, optId1)))
                .andExpect(status().isConflict());

        // optId2 is now stale because optId1 changed standby status & stateVersion -> 409 Conflict
        mockMvc.perform(post("/api/optimization/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": %d, \"optimizationId\": %d}".formatted(runId, optId2)))
                .andExpect(status().isConflict());

        // Create a RED line preview before advancing ticks, then advance 2 ticks to verify:
        // (a) deployed SP-01 actually operates and moves on BLUE, and (b) optId3 becomes stale -> 409
        long optId3 = objectMapper.readTree(
                mockMvc.perform(post("/api/optimization/preview")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"runId\": %d, \"lineCode\": \"RED\"}".formatted(runId)))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString()
        ).get("optimizationId").asLong();

        simulationService.advanceTicks(runId, 2);
        mockMvc.perform(get("/api/simulation/" + runId + "/state"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trains[5].trainCode").value("SP-01"))
                .andExpect(jsonPath("$.trains[5].status").value("ACTIVE"))
                .andExpect(jsonPath("$.trains[5].progressPct").value(org.hamcrest.Matchers.greaterThan(0.0)));

        // Preview optId3 created before advancing ticks is now stale -> 409 Conflict
        mockMvc.perform(post("/api/optimization/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": %d, \"optimizationId\": %d}".formatted(runId, optId3)))
                .andExpect(status().isConflict());

        // Confirm existing network & analytics endpoints still work seamlessly
        mockMvc.perform(get("/api/network")).andExpect(status().isOk());
        mockMvc.perform(get("/api/analytics/timeseries").param("runId", String.valueOf(runId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points[3].optimizationApplied").value(true));
    }

    @Test
    void returnsConflictWhenNoFeasibleCandidateExists() throws Exception {
        // Case A: Only 2 healthy BLUE trains left (h_fleet = 36 / 2 = 18.0 > maxHeadway = 10.0)
        long lowFleetRun = simulationService.createRun(
                new CreateRunRequest("Low Fleet Infeasible", "NORMAL", "08:00")).runId();
        List<TrainPositionEntity> positions = posRepo.findByRunIdAndTickOrderByIdAsc(lowFleetRun, 0);
        for (TrainPositionEntity p : positions) {
            long tid = p.getTrain().getId();
            if (tid == 3L || tid == 4L || tid == 5L || tid == 6L) {
                p.setStatus("MAINTENANCE");
                posRepo.save(p);
            }
        }

        mockMvc.perform(post("/api/optimization/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": %d, \"lineCode\": \"BLUE\"}".formatted(lowFleetRun)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("No feasible optimization candidate exists")));

        // Case B: Zero healthy and zero standby BLUE trains left
        for (TrainPositionEntity p : positions) {
            long tid = p.getTrain().getId();
            if (tid == 1L || tid == 2L) {
                p.setStatus("DISABLED");
                posRepo.save(p);
            }
        }

        mockMvc.perform(post("/api/optimization/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": %d, \"lineCode\": \"BLUE\"}".formatted(lowFleetRun)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("No feasible optimization candidate exists")));
    }

    private void verifyObjectiveFormula(JsonNode kpis, int standbyK, JsonNode weights) {
        double w1 = weights.get("weightWait").asDouble();
        double w2 = weights.get("weightCrowd").asDouble();
        double w3 = weights.get("weightDenied").asDouble();
        double w4 = weights.get("weightStandby").asDouble();

        double avgWait = kpis.get("avgWaitMin").asDouble();
        double crowdPenalty = kpis.get("overcrowdingPenalty").asDouble();
        int denied = kpis.get("deniedBoardings").asInt();
        double reportedJ = kpis.get("objectiveScore").asDouble();

        double expectedJ = w1 * avgWait + w2 * crowdPenalty + w3 * (denied / 10.0) + w4 * standbyK;
        assertThat(reportedJ).isCloseTo(expectedJ, within(0.05));
    }
}
