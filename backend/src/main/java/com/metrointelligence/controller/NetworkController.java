package com.metrointelligence.controller;

import com.metrointelligence.dto.NetworkResponse;
import com.metrointelligence.service.NetworkService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes static metro network topology for the React Control Center SVG map and fleet views.
 */
@RestController
@RequestMapping("/api")
public class NetworkController {

    private final NetworkService networkService;

    public NetworkController(NetworkService networkService) {
        this.networkService = networkService;
    }

    @GetMapping("/network")
    public ResponseEntity<NetworkResponse> getNetwork() {
        return ResponseEntity.ok(networkService.getNetwork());
    }
}
