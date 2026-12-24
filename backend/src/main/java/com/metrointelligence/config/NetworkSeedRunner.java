package com.metrointelligence.config;

import com.metrointelligence.service.NetworkSeedService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Triggers idempotent demo topology seeding once on Spring Boot application startup.
 */
@Component
public class NetworkSeedRunner implements ApplicationRunner {

    private final NetworkSeedService networkSeedService;

    public NetworkSeedRunner(NetworkSeedService networkSeedService) {
        this.networkSeedService = networkSeedService;
    }

    @Override
    public void run(ApplicationArguments args) {
        networkSeedService.seedIfEmpty();
    }
}
