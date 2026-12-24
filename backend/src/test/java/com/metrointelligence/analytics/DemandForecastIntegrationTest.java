package com.metrointelligence.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.metrointelligence.dto.CreateRunRequest;
import com.metrointelligence.repository.PassengerQueueRepository;
import com.metrointelligence.service.SimulationService;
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
class DemandForecastIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private SimulationService simulationService;
    @Autowired private PassengerQueueRepository queueRepo;

    @Test
    void forecastEndpointUsesPersistedFlowAndKeepsForecastSeparateFromObserved() throws Exception {
        long runId = simulationService.createRun(
                new CreateRunRequest("Demand Forecast Run", "PEAK_HOUR", "08:00")).runId();
        simulationService.advanceTicks(runId, 4);

        int queueCountBefore = queueRepo.findByRunIdAndTickOrderByStationIdAsc(runId, 4).size();

        MvcResult postRes = mockMvc.perform(post("/api/analytics/demand-forecast")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "runId": %d,
                                  "stationCode": "BL-03",
                                  "forecastIntervals": [15, 30, 60]
                                }
                                """.formatted(runId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runId").value(runId))
                .andExpect(jsonPath("$.stationCode").value("BL-03"))
                .andExpect(jsonPath("$.scenario").value("PEAK_HOUR"))
                .andExpect(jsonPath("$.forecastType").value("FORECAST_SEPARATE_FROM_OBSERVED"))
                .andExpect(jsonPath("$.modelSource").value(org.hamcrest.Matchers.anyOf(
                        org.hamcrest.Matchers.is("PYTHON_ML"),
                        org.hamcrest.Matchers.is("JAVA_FALLBACK"))))
                .andExpect(jsonPath("$.forecasts.length()").value(3))
                .andExpect(jsonPath("$.forecasts[0].intervalMinutes").value(15))
                .andExpect(jsonPath("$.forecasts[1].intervalMinutes").value(30))
                .andExpect(jsonPath("$.forecasts[2].intervalMinutes").value(60))
                .andReturn();

        System.out.println("SAMPLE_DEMAND_FORECAST=" + postRes.getResponse().getContentAsString());

        // GET endpoint works identically
        MvcResult getRes = mockMvc.perform(get("/api/analytics/demand-forecast")
                        .param("runId", String.valueOf(runId))
                        .param("stationCode", "BL-03"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stationCode").value("BL-03"))
                .andExpect(jsonPath("$.forecasts.length()").value(3))
                .andReturn();

        // Deterministic equality across identical POST & GET calls
        assertThat(getRes.getResponse().getContentAsString())
                .isEqualTo(postRes.getResponse().getContentAsString());

        // Observed passenger_queues table was NOT modified by forecasting
        assertThat(queueRepo.findByRunIdAndTickOrderByStationIdAsc(runId, 4)).hasSize(queueCountBefore);

        // Validation errors
        mockMvc.perform(post("/api/analytics/demand-forecast")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": 999999, \"stationCode\": \"BL-03\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/analytics/demand-forecast")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": %d, \"stationCode\": \"NO-SUCH\"}".formatted(runId)))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/analytics/demand-forecast")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runId\": %d, \"stationCode\": \"BL-03\", \"forecastIntervals\": [45]}".formatted(runId)))
                .andExpect(status().isBadRequest());
    }
}
