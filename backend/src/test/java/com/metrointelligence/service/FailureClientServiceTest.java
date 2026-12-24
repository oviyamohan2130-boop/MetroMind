package com.metrointelligence.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.metrointelligence.dto.FailureBatchRequest;
import com.metrointelligence.dto.FailureBatchResponse;
import com.metrointelligence.dto.RiskLevel;
import com.metrointelligence.dto.TelemetryItem;
import java.net.SocketTimeoutException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class FailureClientServiceTest {

    private MockRestServiceServer mockServer;
    private FailureClientService failureClientService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:8000");
        mockServer = MockRestServiceServer.bindTo(builder).build();
        failureClientService = new FailureClientService(builder.build());
    }

    @Test
    void returnsFastApiPredictionsWhenServiceReturns200() {
        String responseJson = """
                {
                  "modelSource": "FASTAPI_ML",
                  "modelVersion": "rf-v1-synthetic",
                  "predictions": [
                    {
                      "trainCode": "B-02",
                      "failureProbability": 0.782,
                      "riskLevel": "HIGH",
                      "topFactors": ["Elevated motor temperature", "High vibration reading"]
                    }
                  ]
                }
                """;

        mockServer.expect(requestTo("http://localhost:8000/predict/failure-batch"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        FailureBatchResponse response = failureClientService.evaluateBatch(sampleRequest());

        mockServer.verify();
        assertThat(response.modelSource()).isEqualTo("FASTAPI_ML");
        assertThat(response.modelVersion()).isEqualTo("rf-v1-synthetic");
        assertThat(response.predictions()).hasSize(1);
        assertThat(response.predictions().get(0).trainCode()).isEqualTo("B-02");
        assertThat(response.predictions().get(0).riskLevel()).isEqualTo(RiskLevel.HIGH);
    }

    @Test
    void activatesJavaFallbackWhenFastApiReturns503() {
        String detailJson = """
                {"detail": "Model not trained yet (Hour 0-2 skeleton). Use JAVA_FALLBACK."}
                """;

        mockServer.expect(requestTo("http://localhost:8000/predict/failure-batch"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServiceUnavailable()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(detailJson));

        FailureBatchResponse response = failureClientService.evaluateBatch(sampleRequest());

        mockServer.verify();
        assertThat(response.modelSource()).isEqualTo("JAVA_FALLBACK");
        assertThat(response.modelVersion()).isEqualTo("rule-v1");
        assertThat(response.predictions()).hasSize(2);

        assertThat(response.predictions().get(0).trainCode()).isEqualTo("B-01");
        assertThat(response.predictions().get(0).riskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(response.predictions().get(0).topFactors()).isEmpty();

        assertThat(response.predictions().get(1).trainCode()).isEqualTo("B-02");
        assertThat(response.predictions().get(1).riskLevel()).isEqualTo(RiskLevel.HIGH);
        assertThat(response.predictions().get(1).failureProbability()).isGreaterThanOrEqualTo(0.70);
        assertThat(response.predictions().get(1).topFactors())
                .contains("Elevated motor temperature", "High vibration reading", "Low brake pressure");
    }

    @Test
    void activatesJavaFallbackWhenConnectionTimesOut() {
        mockServer.expect(requestTo("http://localhost:8000/predict/failure-batch"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(request -> {
                    throw new java.net.SocketTimeoutException("Read timed out");
                });

        FailureBatchResponse response = failureClientService.evaluateBatch(sampleRequest());

        mockServer.verify();
        assertThat(response.modelSource()).isEqualTo("JAVA_FALLBACK");
        assertThat(response.predictions()).hasSize(2);
    }

    private FailureBatchRequest sampleRequest() {
        return new FailureBatchRequest(
                1L,
                15,
                List.of(
                        new TelemetryItem("B-01", 68.2, 7.3, 1.9, 0, 18420.0, 94.5),
                        new TelemetryItem("B-02", 96.4, 5.1, 7.8, 4, 48250.5, 312.0)
                )
        );
    }
}
