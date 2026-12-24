package com.metrointelligence.simulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.metrointelligence.entity.PassengerQueueEntity;
import com.metrointelligence.entity.SimulationRunEntity;
import com.metrointelligence.entity.StationEntity;
import com.metrointelligence.entity.TrainEntity;
import com.metrointelligence.entity.TrainPositionEntity;
import com.metrointelligence.repository.AlertRepository;
import com.metrointelligence.repository.DisruptionRepository;
import com.metrointelligence.repository.FailurePredictionRepository;
import com.metrointelligence.repository.PassengerEventRepository;
import com.metrointelligence.repository.PassengerQueueRepository;
import com.metrointelligence.repository.SimulationRunRepository;
import com.metrointelligence.repository.SimulationStateRepository;
import com.metrointelligence.repository.StationRepository;
import com.metrointelligence.repository.TrainPositionRepository;
import com.metrointelligence.repository.TrainRepository;
import com.metrointelligence.repository.TrainTelemetryRepository;
import com.metrointelligence.service.PassengerFlowService;
import com.metrointelligence.service.SimulationService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SimulationEngineIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private SimulationService simulationService;
    @Autowired private PassengerFlowService passengerFlowService;
    @Autowired private SimulationRunRepository runRepo;
    @Autowired private SimulationStateRepository stateRepo;
    @Autowired private TrainPositionRepository posRepo;
    @Autowired private PassengerQueueRepository queueRepo;
    @Autowired private PassengerEventRepository eventRepo;
    @Autowired private TrainTelemetryRepository telemetryRepo;
    @Autowired private FailurePredictionRepository predictionRepo;
    @Autowired private DisruptionRepository disruptionRepo;
    @Autowired private AlertRepository alertRepo;
    @Autowired private StationRepository stationRepo;
    @Autowired private TrainRepository trainRepo;

    @Test
    void createTickAdvanceMoveAndRetrieveStateWithPersistence() throws Exception {
        // 1. Create simulation run
        MvcResult createResult = mockMvc.perform(post("/api/simulation/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Normal Test Run","scenario":"NORMAL","simStartTime":"08:00"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.scenario").value("NORMAL"))
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.currentTick").value(0))
                .andExpect(jsonPath("$.simClockTime").value("08:00"))
                .andReturn();

        long runId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("runId").asLong();

        // 2. Advance 1 tick via /tick
        MvcResult tickResult = mockMvc.perform(post("/api/simulation/" + runId + "/tick"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previousTick").value(0))
                .andExpect(jsonPath("$.currentTick").value(1))
                .andExpect(jsonPath("$.simClockTime").value("08:01"))
                .andExpect(jsonPath("$.modelSource").value("JAVA_FALLBACK"))
                .andReturn();

        String tickJson = tickResult.getResponse().getContentAsString();
        System.out.println("SAMPLE_TICK_RESPONSE=" + tickJson);

        // 3. Advance 3 more ticks via /advance
        mockMvc.perform(post("/api/simulation/" + runId + "/advance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"steps\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentTick").value(4))
                .andExpect(jsonPath("$.stepsExecuted").value(3))
                .andExpect(jsonPath("$.simClockTime").value("08:04"));

        // 4. Verify train movement (B-01 starts BL-01->BL-02 progress 0, travel 3m; after 1 tick progress advances)
        Long b01Id = trainRepo.findByTrainCode("B-01").orElseThrow().getId();
        List<TrainPositionEntity> tick0 = posRepo.findByRunIdAndTickOrderByIdAsc(runId, 0);
        List<TrainPositionEntity> tick1 = posRepo.findByRunIdAndTickOrderByIdAsc(runId, 1);
        TrainPositionEntity b01t0 = tick0.stream().filter(p -> b01Id.equals(p.getTrain().getId())).findFirst().orElseThrow();
        TrainPositionEntity b01t1 = tick1.stream().filter(p -> b01Id.equals(p.getTrain().getId())).findFirst().orElseThrow();
        assertThat(b01t1.getProgressPct()).isGreaterThan(b01t0.getProgressPct());

        // 5. Verify passenger arrivals, events, telemetry (10 active trains), and failure predictions persisted
        assertThat(queueRepo.findByRunIdAndTickOrderByStationIdAsc(runId, 4)).hasSize(12);
        assertThat(queueRepo.findByRunIdAndTickOrderByStationIdAsc(runId, 4).stream()
                .mapToInt(PassengerQueueEntity::getArrivedThisTick).sum()).isGreaterThan(0);
        assertThat(eventRepo.findByRunIdAndTickOrderByIdAsc(runId, 1)).isNotEmpty();
        assertThat(telemetryRepo.findByRunIdAndTickOrderByTrainIdAsc(runId, 4)).hasSize(10);
        assertThat(predictionRepo.findByRunIdAndTickOrderByTrainIdAsc(runId, 4)).hasSize(10);
        assertThat(stateRepo.findByRunIdOrderByTickAsc(runId)).hasSize(5); // ticks 0..4

        // 6. Retrieve state via both /api/simulation/{runId}/state and frontend alias /api/simulation/runs/{runId}/state
        MvcResult stateRes = mockMvc.perform(get("/api/simulation/" + runId + "/state"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runId").value(runId))
                .andExpect(jsonPath("$.currentTick").value(4))
                .andExpect(jsonPath("$.passengerQueues.length()").value(12))
                .andExpect(jsonPath("$.trains.length()").value(12))
                .andReturn();
        System.out.println("SAMPLE_STATE_RESPONSE=" + stateRes.getResponse().getContentAsString());

        mockMvc.perform(get("/api/simulation/runs/" + runId + "/state"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runId").value(runId));
    }

    @Test
    @Transactional
    void boardingRespectsTrainCapacityAndRecordsDeniedBoardings() {
        var created = simulationService.createRun(
                new com.metrointelligence.dto.CreateRunRequest("Capacity Test", "NORMAL", "08:00"));
        SimulationRunEntity run = runRepo.findById(created.runId()).orElseThrow();
        List<StationEntity> stations = stationRepo.findAllWithLineOrderByIdAsc();
        StationEntity hub = stations.stream()
                .filter(s -> "BL-03".equals(s.getStationCode()))
                .findFirst().orElseThrow();
        TrainEntity b02 = trainRepo.findByTrainCode("B-02").orElseThrow();

        // Set up an overcrowded queue (350 waiting) and a nearly full boarding train (280/300 onboard)
        PassengerQueueEntity prevQueue = new PassengerQueueEntity();
        prevQueue.setRun(run);
        prevQueue.setStation(hub);
        prevQueue.setTick(0);
        prevQueue.setWaitingPassengers(350);

        TrainPositionEntity boardingPos = new TrainPositionEntity();
        boardingPos.setRun(run);
        boardingPos.setTrain(b02);
        boardingPos.setTick(1);
        boardingPos.setCurrentStation(hub);
        boardingPos.setDirection("FORWARD");
        boardingPos.setProgressPct(BigDecimal.ZERO);
        boardingPos.setOnboardPassengers(280);
        boardingPos.setLoadFactorPct(new BigDecimal("93.33"));
        boardingPos.setStatus("BOARDING");
        boardingPos.setDwellRemainingTicks(1);

        PassengerFlowService.FlowTickResult result = passengerFlowService.processTick(
                run, 1, List.of(hub), List.of(prevQueue), List.of(boardingPos));

        PassengerQueueEntity updated = result.queues().get(0);
        assertThat(boardingPos.getOnboardPassengers()).isLessThanOrEqualTo(b02.getCapacity());
        assertThat(updated.getBoardedThisTick()).isGreaterThan(0);
        assertThat(updated.getDeniedBoardings()).isGreaterThan(0);
        assertThat(updated.getWaitingPassengers()).isEqualTo(updated.getDeniedBoardings());
        assertThat(eventRepo.findByRunIdAndTickOrderByIdAsc(run.getId(), 1))
                .anyMatch(e -> "DENIED_BOARDING".equals(e.getEventType()));
    }

    @Test
    void pauseResumeScenarioAndBreakdownHandlingWorkProperly() throws Exception {
        var created = simulationService.createRun(
                new com.metrointelligence.dto.CreateRunRequest("Lifecycle Test", "NORMAL", "08:00"));
        long runId = created.runId();

        // Pause prevents advancing ticks (409 Conflict)
        mockMvc.perform(post("/api/simulation/" + runId + "/pause"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAUSED"));

        mockMvc.perform(post("/api/simulation/" + runId + "/tick"))
                .andExpect(status().isConflict());

        // Resume restores ticking
        mockMvc.perform(post("/api/simulation/" + runId + "/resume"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RUNNING"));

        // Switch to PEAK_HOUR and confirm higher scenario recorded
        mockMvc.perform(post("/api/simulation/" + runId + "/scenario")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scenario\":\"PEAK_HOUR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previousScenario").value("NORMAL"))
                .andExpect(jsonPath("$.scenario").value("PEAK_HOUR"));

        // Switch to BREAKDOWN, advance 1 tick, verify B-02 disabled, disruption & alerts created
        mockMvc.perform(post("/api/simulation/" + runId + "/scenario")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scenario\":\"BREAKDOWN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scenario").value("BREAKDOWN"));

        mockMvc.perform(post("/api/simulation/" + runId + "/tick"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kpis.activeDisruptions").value(1))
                .andExpect(jsonPath("$.kpis.highRiskTrains").value(1));

        assertThat(disruptionRepo.findByRunIdAndIsActiveTrueOrderByTickStartedAsc(runId))
                .anyMatch(d -> "TRAIN_BREAKDOWN".equals(d.getDisruptionType()));
        assertThat(alertRepo.findByRunIdOrderByTickDescIdDesc(runId))
                .anyMatch(a -> "BREAKDOWN".equals(a.getAlertType()) && "CRITICAL".equals(a.getSeverity()));
        assertThat(alertRepo.findByRunIdOrderByTickDescIdDesc(runId))
                .anyMatch(a -> "PREDICTIVE_FAILURE".equals(a.getAlertType()));
    }

    @Test
    void identicalRunsProduceDeterministicResults() throws Exception {
        long runA = simulationService.createRun(
                new com.metrointelligence.dto.CreateRunRequest("Determinism A", "PEAK_HOUR", "09:00")).runId();
        long runB = simulationService.createRun(
                new com.metrointelligence.dto.CreateRunRequest("Determinism B", "PEAK_HOUR", "09:00")).runId();

        var tickA = simulationService.advanceTicks(runA, 5);
        var tickB = simulationService.advanceTicks(runB, 5);

        assertThat(tickA.kpis()).isEqualTo(tickB.kpis());
        assertThat(tickA.simClockTime()).isEqualTo(tickB.simClockTime());

        JsonNode stateA = objectMapper.valueToTree(simulationService.getSimulationState(runA));
        JsonNode stateB = objectMapper.valueToTree(simulationService.getSimulationState(runB));
        assertThat(stateA.get("passengerQueues")).isEqualTo(stateB.get("passengerQueues"));
        assertThat(stateA.get("trains")).isEqualTo(stateB.get("trains"));
    }
}
