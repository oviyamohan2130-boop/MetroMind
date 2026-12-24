package com.metrointelligence.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.metrointelligence.dto.FastApiDemandForecastRequest;
import com.metrointelligence.dto.FastApiDemandForecastResponse;
import java.net.SocketTimeoutException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class DemandForecastClientServiceTest {

    private MockRestServiceServer mockServer;
    private DemandForecastClientService clientService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:8000");
        mockServer = MockRestServiceServer.bindTo(builder).build();
        clientService = new DemandForecastClientService(builder.build());
    }

    @Test
    void returnsPythonMlResponseOnHttp200() {
        String json = """
                {
                  "stationCode": "BL-03",
                  "scenario": "PEAK_HOUR",
                  "modelSource": "PYTHON_ML",
                  "modelVersion": "demand-rf-v1-synthetic",
                  "evaluationMetrics": {"mae": 42.777, "rmse": 72.329, "r2Score": 0.9868},
                  "forecasts": [
                    {"intervalMinutes": 15, "predictedArrivals": 810.5, "predictedTotalDemand": 990.5},
                    {"intervalMinutes": 30, "predictedArrivals": 1580.0, "predictedTotalDemand": 1760.0},
                    {"intervalMinutes": 60, "predictedArrivals": 2990.25, "predictedTotalDemand": 3170.25}
                  ]
                }
                """;

        mockServer.expect(requestTo("http://localhost:8000/predict/demand-forecast"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        FastApiDemandForecastResponse resp = clientService.forecast(sampleRequest(), 22.0);
        mockServer.verify();

        assertThat(resp.modelSource()).isEqualTo("PYTHON_ML");
        assertThat(resp.modelVersion()).isEqualTo("demand-rf-v1-synthetic");
        assertThat(resp.evaluationMetrics().r2Score()).isEqualTo(0.9868);
        assertThat(resp.forecasts()).hasSize(3);
    }

    @Test
    void activatesDeterministicJavaFallbackOnHttp503() {
        mockServer.expect(requestTo("http://localhost:8000/predict/demand-forecast"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServiceUnavailable());

        FastApiDemandForecastResponse resp = clientService.forecast(sampleRequest(), 22.0);
        mockServer.verify();

        assertThat(resp.modelSource()).isEqualTo("JAVA_FALLBACK");
        assertThat(resp.modelVersion()).isEqualTo("demand-rule-v1");
        assertThat(resp.evaluationMetrics()).isNull();
        assertThat(resp.forecasts()).hasSize(3);
        resp.forecasts().forEach(f -> {
            assertThat(f.predictedArrivals()).isGreaterThanOrEqualTo(0.0);
            assertThat(f.predictedTotalDemand()).isEqualTo(180.0 + f.predictedArrivals());
        });
    }

    @Test
    void activatesDeterministicJavaFallbackOnTimeout() {
        mockServer.expect(requestTo("http://localhost:8000/predict/demand-forecast"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(req -> {
                    throw new SocketTimeoutException("Read timed out");
                });

        FastApiDemandForecastResponse resp = clientService.forecast(sampleRequest(), 22.0);
        mockServer.verify();

        assertThat(resp.modelSource()).isEqualTo("JAVA_FALLBACK");
        assertThat(resp.forecasts()).hasSize(3);
    }

    private FastApiDemandForecastRequest sampleRequest() {
        return new FastApiDemandForecastRequest(
                1L, "BL-03", "PEAK_HOUR", 180, 55.0, 40.0, 12, 8, 1, 825.0, List.of(15, 30, 60));
    }
}
