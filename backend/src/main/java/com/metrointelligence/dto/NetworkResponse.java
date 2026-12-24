package com.metrointelligence.dto;

import java.util.List;

/**
 * Response payload for GET /api/network matching docs/API_CONTRACTS.md and frontend expectations.
 */
public record NetworkResponse(
        List<MetroLineDto> lines,
        List<StationDto> stations,
        List<RouteConnectionDto> routeConnections,
        List<NetworkTrainDto> trains
) {
}
