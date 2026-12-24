package com.metrointelligence.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.metrointelligence.config.RestClientConfig;
import com.metrointelligence.exception.GlobalExceptionHandler;
import com.metrointelligence.service.FailureClientService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MaintenanceController.class)
@Import({FailureClientService.class, RestClientConfig.class, GlobalExceptionHandler.class})
class MaintenanceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsConsistentFallbackResponseWhenAiServiceUnavailableOr503() throws Exception {
        String requestJson = """
                {
                  "runId": 1,
                  "tick": 15,
                  "items": [
                    {
                      "trainCode": "B-01",
                      "motorTempC": 68.2,
                      "brakePressureBar": 7.3,
                      "vibrationMmS": 1.9,
                      "doorFaultCount": 0,
                      "mileageKm": 18420.0,
                      "hoursSinceMaintenance": 94.5
                    },
                    {
                      "trainCode": "B-02",
                      "motorTempC": 96.4,
                      "brakePressureBar": 5.1,
                      "vibrationMmS": 7.8,
                      "doorFaultCount": 4,
                      "mileageKm": 48250.5,
                      "hoursSinceMaintenance": 312.0
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/maintenance/failure-batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modelSource").value("JAVA_FALLBACK"))
                .andExpect(jsonPath("$.modelVersion").value("rule-v1"))
                .andExpect(jsonPath("$.predictions.length()").value(2))
                .andExpect(jsonPath("$.predictions[0].trainCode").value("B-01"))
                .andExpect(jsonPath("$.predictions[0].riskLevel").value("LOW"))
                .andExpect(jsonPath("$.predictions[1].trainCode").value("B-02"))
                .andExpect(jsonPath("$.predictions[1].riskLevel").value("HIGH"));
    }

    @Test
    void returnsBadRequestWhenItemsMissing() throws Exception {
        String requestJson = """
                {
                  "runId": 1,
                  "trainCodes": ["B-01", "B-02"]
                }
                """;

        mockMvc.perform(post("/api/maintenance/failure-batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/maintenance/failure-batch"));
    }
}
