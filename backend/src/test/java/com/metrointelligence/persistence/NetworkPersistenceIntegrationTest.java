package com.metrointelligence.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.metrointelligence.repository.MetroLineRepository;
import com.metrointelligence.repository.RouteConnectionRepository;
import com.metrointelligence.repository.StationRepository;
import com.metrointelligence.repository.TrainRepository;
import com.metrointelligence.service.NetworkSeedService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NetworkPersistenceIntegrationTest {

    private static final List<String> REQUIRED_TABLES = List.of(
            "metro_lines",
            "stations",
            "route_connections",
            "trains",
            "simulation_runs",
            "simulation_states",
            "train_positions",
            "passenger_queues",
            "passenger_events",
            "train_telemetry",
            "failure_predictions",
            "disruptions",
            "alerts",
            "optimization_results"
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MetroLineRepository metroLineRepository;

    @Autowired
    private StationRepository stationRepository;

    @Autowired
    private RouteConnectionRepository routeConnectionRepository;

    @Autowired
    private TrainRepository trainRepository;

    @Autowired
    private NetworkSeedService networkSeedService;

    @Test
    void allFourteenTablesAreMappedAndCreated() {
        List<String> existingTables = jdbcTemplate.queryForList(
                "SELECT LOWER(TABLE_NAME) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'public'",
                String.class
        );
        assertThat(existingTables).containsAll(REQUIRED_TABLES);
    }

    @Test
    void topologyIsSeededOnceAndRepeatedSeedingIsIdempotent() {
        assertThat(metroLineRepository.count()).isEqualTo(2);
        assertThat(stationRepository.count()).isEqualTo(12);
        assertThat(routeConnectionRepository.count()).isEqualTo(11);
        assertThat(trainRepository.count()).isEqualTo(12);

        // Simulate restart / re-running startup seeding
        networkSeedService.seedIfEmpty();
        networkSeedService.seedIfEmpty();

        assertThat(metroLineRepository.count()).isEqualTo(2);
        assertThat(stationRepository.count()).isEqualTo(12);
        assertThat(routeConnectionRepository.count()).isEqualTo(11);
        assertThat(trainRepository.count()).isEqualTo(12);
    }

    @Test
    void getNetworkReturnsSeededTopologyMatchingExactApiContract() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/network")
                        .header("Origin", "http://localhost:5173"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.lines.length()").value(2))
                .andExpect(jsonPath("$.lines[0].code").value("BLUE"))
                .andExpect(jsonPath("$.lines[0].colorHex").value("#2563EB"))
                .andExpect(jsonPath("$.lines[1].code").value("RED"))
                .andExpect(jsonPath("$.lines[1].colorHex").value("#DC2626"))
                .andExpect(jsonPath("$.stations.length()").value(12))
                .andExpect(jsonPath("$.stations[2].stationCode").value("BL-03"))
                .andExpect(jsonPath("$.stations[2].isInterchange").value(true))
                .andExpect(jsonPath("$.stations[2].interchangeGroup").value("HUB_CENTRAL"))
                .andExpect(jsonPath("$.stations[8].stationCode").value("RD-03"))
                .andExpect(jsonPath("$.stations[8].isInterchange").value(true))
                .andExpect(jsonPath("$.stations[8].interchangeGroup").value("HUB_CENTRAL"))
                .andExpect(jsonPath("$.routeConnections.length()").value(11))
                .andExpect(jsonPath("$.routeConnections[10].connectionType").value("TRANSFER"))
                .andExpect(jsonPath("$.routeConnections[10].fromStationCode").value("BL-03"))
                .andExpect(jsonPath("$.routeConnections[10].toStationCode").value("RD-03"))
                .andExpect(jsonPath("$.trains.length()").value(12))
                .andExpect(jsonPath("$.trains[5].trainCode").value("SP-01"))
                .andExpect(jsonPath("$.trains[5].isStandby").value(true))
                .andExpect(jsonPath("$.trains[11].trainCode").value("SP-02"))
                .andExpect(jsonPath("$.trains[11].isStandby").value(true))
                .andReturn();

        System.out.println("GET_NETWORK_ACTUAL_RESPONSE=" + result.getResponse().getContentAsString());
    }
}
