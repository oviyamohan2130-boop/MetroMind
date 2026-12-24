package com.metrointelligence.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Configures the shared RestClient used to communicate with the Python FastAPI ML service.
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient aiServiceRestClient(
            @Value("${metro.ai-service.base-url:http://localhost:8000}") String baseUrl,
            @Value("${metro.ai-service.timeout-ms:2000}") long timeoutMs) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        Duration timeout = Duration.ofMillis(timeoutMs);
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);

        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }
}
