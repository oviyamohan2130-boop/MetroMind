package com.metrointelligence.operations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.metrointelligence.dto.CreateRunRequest;
import com.metrointelligence.entity.SimulationRunEntity;
import com.metrointelligence.repository.AlertRepository;
import com.metrointelligence.repository.DisruptionRepository;
import com.metrointelligence.repository.SimulationRunRepository;
import com.metrointelligence.repository.SimulationStateRepository;
import com.metrointelligence.service.SimulationService;
import java.math.BigDecimal;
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
class OperationalApisIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private SimulationService simulationService;
    @Autowired private DisruptionRepository disruptionRepo;
    @Autowired private AlertRepository alertRepo;
    @Autowired private SimulationRunRepository runRepo;
    @Autowired private SimulationStateRepository stateRepo;

    @Test
    void disruptionCreateResolveAndDuplicateAlertSuppressionWork() throws Exception {
        long runId = simulationService.createRun(
                new CreateRunRequest("Disruption API Test", "NORMAL", "08:00")).runId();
        simulationService.advanceTicks(runId, 2);

        // Create TRAIN_BREAKDOWN disruption on B-02
        MvcResult createRes = mockMvc.perform(post("/api/disruptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "runId": %d,
                                  "disruptionType": "TRAIN_BREAKDOWN",
                                  "severity": "HIGH",
                                  "trainCode": "B-02",
                                  "stationCode": "BL-03",
                                  "description": "Simulated traction fault at Central Interchange"
                                }
                                """.formatted(runId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.runId").value(runId))
                .andExpect(jsonPath("$.disruptionType").value("TRAIN_BREAKDOWN"))
                .andExpect(jsonPath("$.severity").value("HIGH"))
                .andExpect(jsonPath("$.trainCode").value("B-02"))
                .andExpect(jsonPath("$.stationCode").value("BL-03"))
                .andExpect(jsonPath("$.tickStarted").value(2))
                .andExpect(jsonPath("$.tickResolved").isEmpty())
                .andExpect(jsonPath("$.isActive").value(true))
                .andReturn();

        String createdBody = createRes.getResponse().getContentAsString();
        System.out.println("SAMPLE_DISRUPTION_CREATE=" + createdBody);
        long disruptionId = objectMapper.readTree(createdBody).get("id").asLong();

        // Triggering a second identical breakdown must NOT duplicate the unacknowledged alert
        mockMvc.perform(post("/api/disruptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "runId": %d,
                                  "disruptionType": "TRAIN_BREAKDOWN",
                                  "severity": "HIGH",
                                  "trainCode": "B-02",
                                  "stationCode": "BL-03",
                                  "description": "Duplicate fault report"
                                }
                                """.formatted(runId)))
                .andExpect(status().isCreated());

        long breakdownAlerts = alertRepo.findByRunIdOrderByTickDescIdDesc(runId).stream()
                .filter(a -> "BREAKDOWN".equals(a.getAlertType()) && "B-02".equals(a.getEntityRef()))
                .count();
        assertThat(breakdownAlerts).isEqualTo(1);

        // Create PASSENGER_SURGE and verify crowding alert & persisted state
        mockMvc.perform(post("/api/disruptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "runId": %d,
                                  "disruptionType": "PASSENGER_SURGE",
                                  "severity": "MEDIUM",
                                  "stationCode": "BL-02",
                                  "description": "Commuter surge at Tech Park"
                                }
                                """.formatted(runId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.disruptionType").value("PASSENGER_SURGE"))
                .andExpect(jsonPath("$.stationCode").value("BL-02"));

        // Verify persistence and train status updated in simulation state
        assertThat(disruptionRepo.findByRunIdAndIsActiveTrueOrderByTickStartedAsc(runId)).hasSize(3);
        mockMvc.perform(get("/api/simulation/" + runId + "/state"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kpis.activeDisruptions").value(3))
                .andExpect(jsonPath("$.trains[1].status").value("DISABLED"));

        // Advance 1 tick and resolve first disruption
        simulationService.advanceTicks(runId, 1);

        MvcResult resolveRes = mockMvc.perform(post("/api/disruptions/" + disruptionId + "/resolve"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(disruptionId))
                .andExpect(jsonPath("$.isActive").value(false))
                .andExpect(jsonPath("$.tickStarted").value(2))
                .andExpect(jsonPath("$.tickResolved").value(3))
                .andExpect(jsonPath("$.restoredTrainCode").value("B-02"))
                .andReturn();
        System.out.println("SAMPLE_DISRUPTION_RESOLVE=" + resolveRes.getResponse().getContentAsString());

        // Resolving already-resolved disruption returns 409 Conflict
        mockMvc.perform(post("/api/disruptions/" + disruptionId + "/resolve"))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidDisruptionIdsAndPayloadsReturnProperErrors() throws Exception {
        mockMvc.perform(post("/api/disruptions/999999/resolve"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        long runId = simulationService.createRun(
                new CreateRunRequest("Validation Test", "NORMAL", "08:00")).runId();

        // Missing trainCode for TRAIN_BREAKDOWN -> 400
        mockMvc.perform(post("/api/disruptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "runId": %d,
                                  "disruptionType": "TRAIN_BREAKDOWN",
                                  "severity": "HIGH",
                                  "description": "Missing train code"
                                }
                                """.formatted(runId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Unknown trainCode -> 404
        mockMvc.perform(post("/api/disruptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "runId": %d,
                                  "disruptionType": "TRAIN_BREAKDOWN",
                                  "severity": "HIGH",
                                  "trainCode": "NO-SUCH-TRAIN",
                                  "description": "Unknown train"
                                }
                                """.formatted(runId)))
                .andExpect(status().isNotFound());
    }

    @Test
    void alertsEndpointRetrievesAndFiltersDeterministically() throws Exception {
        long runId = simulationService.createRun(
                new CreateRunRequest("Alerts Filter Test", "NORMAL", "08:00")).runId();

        mockMvc.perform(post("/api/disruptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "runId": %d,
                                  "disruptionType": "TRAIN_BREAKDOWN",
                                  "severity": "HIGH",
                                  "trainCode": "B-01",
                                  "description": "Door lock fault"
                                }
                                """.formatted(runId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/disruptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "runId": %d,
                                  "disruptionType": "PASSENGER_SURGE",
                                  "severity": "MEDIUM",
                                  "stationCode": "BL-03",
                                  "description": "Interchange surge"
                                }
                                """.formatted(runId)))
                .andExpect(status().isCreated());

        // All alerts
        MvcResult allRes = mockMvc.perform(get("/api/alerts").param("runId", String.valueOf(runId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runId").value(runId))
                .andExpect(jsonPath("$.count").value(2))
                .andExpect(jsonPath("$.alerts.length()").value(2))
                .andReturn();
        System.out.println("SAMPLE_ALERTS_RESPONSE=" + allRes.getResponse().getContentAsString());

        // Filter by severity & alertType & acknowledged
        mockMvc.perform(get("/api/alerts")
                        .param("runId", String.valueOf(runId))
                        .param("acknowledged", "false")
                        .param("severity", "CRITICAL")
                        .param("alertType", "BREAKDOWN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.alerts[0].entityRef").value("B-01"));

        // Missing runId -> 400
        mockMvc.perform(get("/api/alerts"))
                .andExpect(status().isBadRequest());

        // Invalid severity -> 400
        mockMvc.perform(get("/api/alerts")
                        .param("runId", String.valueOf(runId))
                        .param("severity", "INVALID"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void analyticsTimeseriesReturnsChronologicalDataAndHandlesEmptyDataset() throws Exception {
        long runId = simulationService.createRun(
                new CreateRunRequest("Analytics Test", "PEAK_HOUR", "08:00")).runId();
        simulationService.advanceTicks(runId, 4);

        MvcResult tsRes = mockMvc.perform(get("/api/analytics/timeseries")
                        .param("runId", String.valueOf(runId))
                        .param("lastTicks", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runId").value(runId))
                .andExpect(jsonPath("$.points.length()").value(3))
                .andExpect(jsonPath("$.points[0].tick").value(2))
                .andExpect(jsonPath("$.points[1].tick").value(3))
                .andExpect(jsonPath("$.points[2].tick").value(4))
                .andExpect(jsonPath("$.points[2].scenario").value("PEAK_HOUR"))
                .andExpect(jsonPath("$.points[2].avgFailureRisk").isNumber())
                .andExpect(jsonPath("$.points[2].maxFailureRisk").isNumber())
                .andReturn();
        System.out.println("SAMPLE_TIMESERIES_RESPONSE=" + tsRes.getResponse().getContentAsString());

        // Range filtering
        mockMvc.perform(get("/api/analytics/timeseries")
                        .param("runId", String.valueOf(runId))
                        .param("fromTick", "1")
                        .param("toTick", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points.length()").value(2))
                .andExpect(jsonPath("$.points[0].tick").value(1))
                .andExpect(jsonPath("$.points[1].tick").value(2));

        // Empty dataset check (run with zero simulation_states rows)
        SimulationRunEntity emptyRun = new SimulationRunEntity();
        emptyRun.setName("Empty Run");
        emptyRun.setScenario("NORMAL");
        emptyRun.setStatus("CREATED");
        emptyRun.setCurrentTick(0);
        emptyRun.setSimStartTime("08:00");
        emptyRun.setSimClockTime("08:00");
        emptyRun.setBlueHeadwayMin(new BigDecimal("6.00"));
        emptyRun.setRedHeadwayMin(new BigDecimal("6.00"));
        emptyRun = runRepo.save(emptyRun);
        assertThat(stateRepo.findByRunIdOrderByTickAsc(emptyRun.getId())).isEmpty();

        mockMvc.perform(get("/api/analytics/timeseries")
                        .param("runId", String.valueOf(emptyRun.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runId").value(emptyRun.getId()))
                .andExpect(jsonPath("$.points").isArray())
                .andExpect(jsonPath("$.points.length()").value(0));

        // Invalid range -> 400
        mockMvc.perform(get("/api/analytics/timeseries")
                        .param("runId", String.valueOf(runId))
                        .param("fromTick", "5")
                        .param("toTick", "2"))
                .andExpect(status().isBadRequest());
    }
}
