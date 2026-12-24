package com.metrointelligence.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.metrointelligence.config.CorsConfig;
import com.metrointelligence.dto.MetroLineDto;
import com.metrointelligence.dto.NetworkResponse;
import com.metrointelligence.dto.NetworkTrainDto;
import com.metrointelligence.dto.RouteConnectionDto;
import com.metrointelligence.dto.StationDto;
import com.metrointelligence.service.NetworkService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(NetworkController.class)
@Import(CorsConfig.class)
class NetworkControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NetworkService networkService;

    @Test
    void getNetworkSerializesDocumentedJsonContractAndCorsHeader() throws Exception {
        NetworkResponse response = new NetworkResponse(
                List.of(
                        new MetroLineDto(1L, "BLUE", "Blue Line", "#2563EB", 6.0, 2.0, 10.0, 36.0),
                        new MetroLineDto(2L, "RED", "Red Line", "#DC2626", 6.0, 2.0, 10.0, 34.0)
                ),
                List.of(
                        new StationDto(3L, 1L, "BLUE", "BL-03", "Central Interchange", 3, 400, 22.0, true, "HUB_CENTRAL", 420, 235)
                ),
                List.of(
                        new RouteConnectionDto(11L, null, "BL-03", "RD-03", "TRANSFER", 2.0, 0.2, false)
                ),
                List.of(
                        new NetworkTrainDto(1L, "B-01", "BLUE", 300, false, "ACTIVE"),
                        new NetworkTrainDto(6L, "SP-01", "BLUE", 300, true, "STANDBY")
                )
        );
        when(networkService.getNetwork()).thenReturn(response);

        mockMvc.perform(get("/api/network")
                        .header("Origin", "http://localhost:5173"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.lines[0].code").value("BLUE"))
                .andExpect(jsonPath("$.lines[0].colorHex").value("#2563EB"))
                .andExpect(jsonPath("$.stations[0].isInterchange").value(true))
                .andExpect(jsonPath("$.stations[0].interchangeGroup").value("HUB_CENTRAL"))
                .andExpect(jsonPath("$.routeConnections[0].isBlocked").value(false))
                .andExpect(jsonPath("$.trains[1].isStandby").value(true));
    }
}
