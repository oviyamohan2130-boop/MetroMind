package com.metrointelligence.optimization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.metrointelligence.dto.CreateRunRequest;
import com.metrointelligence.dto.KpiMetricDeltaDto;
import com.metrointelligence.dto.KpiSnapshotDto;
import com.metrointelligence.entity.OptimizationResultEntity;
import com.metrointelligence.repository.OptimizationResultRepository;
import com.metrointelligence.service.OptimizationService;
import com.metrointelligence.service.SimulationService;
import java.lang.reflect.Method;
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
class BeforeAfterKpiComparisonIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private SimulationService simulationService;
    @Autowired private OptimizationService optimizationService;
    @Autowired private OptimizationResultRepository optimizationRepo;

    @Test
    void fullBeforeAfterComparisonSeparatesActualAndProjectedAndPersistsSnapshots() throws Exception {
        long runId = simulationService.createRun(
                new CreateRunRequest("KPI Comparison Run", "PEAK_HOUR", "08:00")).runId();
        simulationService.advanceTicks(runId, 3);

        // Preview (at tick 3)
        MvcResult previewRes = mockMvc.perform(post("/api/optimization/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": %d, \"lineCode\": \"BLUE\"}".formatted(runId)))
                .andExpect(status().isOk())
                .andReturn();
        long optId = objectMapper.readTree(previewRes.getResponse().getContentAsString())
                .get("optimizationId").asLong();

        // Calling comparison before apply -> 409 Conflict
        mockMvc.perform(get("/api/optimization/" + optId + "/comparison"))
                .andExpect(status().isConflict());

        // Apply (still at tick 3)
        mockMvc.perform(post("/api/optimization/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": %d, \"optimizationId\": %d}".formatted(runId, optId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPLIED"));

        // Immediately after apply (no new ticks yet) -> honest PENDING_POST_APPLY_TICKS
        MvcResult pendingRes = mockMvc.perform(get("/api/optimization/" + optId + "/comparison"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comparisonStatus").value("PENDING_POST_APPLY_TICKS"))
                .andExpect(jsonPath("$.metricType").value("ACTUAL_MEASURED_SIMULATION_SNAPSHOT"))
                .andExpect(jsonPath("$.beforeTick").value(3))
                .andExpect(jsonPath("$.afterTick").isEmpty())
                .andExpect(jsonPath("$.actualAfterKpis").isEmpty())
                .andExpect(jsonPath("$.projectedComparison.metricType").value("PROJECTED_30MIN_LOOKAHEAD"))
                .andReturn();
        System.out.println("SAMPLE_COMPARISON_PENDING=" + pendingRes.getResponse().getContentAsString());

        // Advance 3 ticks so the applied configuration actually affects simulation behavior
        simulationService.advanceTicks(runId, 3);

        MvcResult measuredRes = mockMvc.perform(get("/api/optimization/" + optId + "/comparison"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runId").value(runId))
                .andExpect(jsonPath("$.comparisonStatus").value("MEASURED"))
                .andExpect(jsonPath("$.metricType").value("ACTUAL_MEASURED_SIMULATION_SNAPSHOT"))
                .andExpect(jsonPath("$.beforeTick").value(3))
                .andExpect(jsonPath("$.afterTick").value(6))
                .andExpect(jsonPath("$.ticksElapsed").value(3))
                .andExpect(jsonPath("$.metricDeltas.length()").value(7))
                .andExpect(jsonPath("$.projectedComparison.metricType").value("PROJECTED_30MIN_LOOKAHEAD"))
                .andReturn();

        String measuredJson = measuredRes.getResponse().getContentAsString();
        System.out.println("SAMPLE_COMPARISON_MEASURED=" + measuredJson);

        // Verify persisted snapshots inside existing optimization_results.rationale_json column
        OptimizationResultEntity persisted = optimizationRepo.findById(optId).orElseThrow();
        JsonNode rationale = objectMapper.readTree(persisted.getRationaleJson());
        assertThat(rationale.has("actualBeforeSnapshot")).isTrue();
        assertThat(rationale.has("actualComparisonSnapshot")).isTrue();
        assertThat(rationale.get("actualComparisonSnapshot").get("beforeTick").asInt()).isEqualTo(3);
        assertThat(rationale.get("actualComparisonSnapshot").get("afterTick").asInt()).isEqualTo(6);

        // Same-tick explicit query reports unchanged KPIs cleanly
        mockMvc.perform(get("/api/optimization/" + optId + "/comparison").param("afterTick", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comparisonStatus").value("SAME_TICK_NO_ELAPSED_SIMULATION"))
                .andExpect(jsonPath("$.ticksElapsed").value(0))
                .andExpect(jsonPath("$.metricDeltas[0].delta").value(0.0))
                .andExpect(jsonPath("$.metricDeltas[0].improvementPct").value(0.0));
    }

    @Test
    void handlesZeroBaselinesAndUnchangedKpisSafely() throws Exception {
        // Call package-private helper via reflection? Same package -> direct call!
        KpiSnapshotDto before = new KpiSnapshotDto(5.0, 80.0, 60.0, 50.0, 200, 0, 0, 0, 0);
        KpiSnapshotDto after = new KpiSnapshotDto(4.0, 80.0, 48.0, 60.0, 200, 12, 0, 0, 0);

        List<KpiMetricDeltaDto> deltas = invokeComputeMetricDeltas(before, after);

        // avgWaitTimeMin: 5.0 -> 4.0 = delta -1.0, +20.0% improvement
        KpiMetricDeltaDto wait = findMetric(deltas, "avgWaitTimeMin");
        assertThat(wait.delta()).isEqualTo(-1.0);
        assertThat(wait.improvementPct()).isEqualTo(20.0);
        assertThat(wait.percentageStatus()).isEqualTo("CALCULATED");

        // maxTrainLoadPct: 80.0 -> 80.0 = unchanged
        KpiMetricDeltaDto maxLoad = findMetric(deltas, "maxTrainLoadPct");
        assertThat(maxLoad.delta()).isEqualTo(0.0);
        assertThat(maxLoad.improvementPct()).isEqualTo(0.0);
        assertThat(maxLoad.percentageStatus()).isEqualTo("UNCHANGED");

        // deniedBoardingsTotal: 0 -> 0 = UNCHANGED_ZERO_BASELINE
        KpiMetricDeltaDto deniedTotal = findMetric(deltas, "deniedBoardingsTotal");
        assertThat(deniedTotal.delta()).isEqualTo(0.0);
        assertThat(deniedTotal.improvementPct()).isEqualTo(0.0);
        assertThat(deniedTotal.percentageStatus()).isEqualTo("UNCHANGED_ZERO_BASELINE");

        // deniedBoardingsTick: 0 -> 12 = UNDEFINED_ZERO_BASELINE (improvementPct null, no NaN/Inf)
        KpiMetricDeltaDto deniedTick = findMetric(deltas, "deniedBoardingsTick");
        assertThat(deniedTick.delta()).isEqualTo(12.0);
        assertThat(deniedTick.improvementPct()).isNull();
        assertThat(deniedTick.percentageStatus()).isEqualTo("UNDEFINED_ZERO_BASELINE");

        // avgCrowdingPct: 50.0 -> 60.0 = delta +10.0, -20.0% (worse)
        KpiMetricDeltaDto crowd = findMetric(deltas, "avgCrowdingPct");
        assertThat(crowd.delta()).isEqualTo(10.0);
        assertThat(crowd.improvementPct()).isEqualTo(-20.0);
        assertThat(crowd.percentageStatus()).isEqualTo("CALCULATED");
    }

    @Test
    void handlesMissingIdsAndInvalidAfterTick() throws Exception {
        mockMvc.perform(get("/api/optimization/999999/comparison"))
                .andExpect(status().isNotFound());

        long runId = simulationService.createRun(
                new CreateRunRequest("Missing Tick Test", "NORMAL", "08:00")).runId();
        simulationService.advanceTicks(runId, 2);

        long optId = objectMapper.readTree(
                mockMvc.perform(post("/api/optimization/preview")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"runId\": %d, \"lineCode\": \"BLUE\"}".formatted(runId)))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString()
        ).get("optimizationId").asLong();

        mockMvc.perform(post("/api/optimization/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": %d, \"optimizationId\": %d}".formatted(runId, optId)))
                .andExpect(status().isOk());

        // afterTick < beforeTick (1 < 2) -> 400 Bad Request
        mockMvc.perform(get("/api/optimization/" + optId + "/comparison").param("afterTick", "1"))
                .andExpect(status().isBadRequest());

        // Non-existent future afterTick (99) -> 404 Not Found
        mockMvc.perform(get("/api/optimization/" + optId + "/comparison").param("afterTick", "99"))
                .andExpect(status().isNotFound());
    }

    @SuppressWarnings("unchecked")
    private List<KpiMetricDeltaDto> invokeComputeMetricDeltas(KpiSnapshotDto before, KpiSnapshotDto after) throws Exception {
        Method m = OptimizationService.class.getDeclaredMethod(
                "computeMetricDeltas", KpiSnapshotDto.class, KpiSnapshotDto.class);
        m.setAccessible(true);
        return (List<KpiMetricDeltaDto>) m.invoke(optimizationService, before, after);
    }

    private KpiMetricDeltaDto findMetric(List<KpiMetricDeltaDto> list, String name) {
        return list.stream().filter(d -> name.equals(d.metric())).findFirst().orElseThrow();
    }
}
