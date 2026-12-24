package com.metrointelligence.service;

import com.metrointelligence.entity.MetroLineEntity;
import com.metrointelligence.entity.RouteConnectionEntity;
import com.metrointelligence.entity.StationEntity;
import com.metrointelligence.entity.TrainEntity;
import com.metrointelligence.repository.MetroLineRepository;
import com.metrointelligence.repository.RouteConnectionRepository;
import com.metrointelligence.repository.StationRepository;
import com.metrointelligence.repository.TrainRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Idempotently seeds the documented demo metro topology into MySQL when empty.
 * Reuses the exact BLUE/RED line, station, HUB_CENTRAL transfer, route connection,
 * and 10-active/2-standby train definitions from the original NetworkService.
 */
@Service
public class NetworkSeedService {

    private static final Logger log = LoggerFactory.getLogger(NetworkSeedService.class);

    private final MetroLineRepository metroLineRepository;
    private final StationRepository stationRepository;
    private final RouteConnectionRepository routeConnectionRepository;
    private final TrainRepository trainRepository;

    public NetworkSeedService(
            MetroLineRepository metroLineRepository,
            StationRepository stationRepository,
            RouteConnectionRepository routeConnectionRepository,
            TrainRepository trainRepository) {
        this.metroLineRepository = metroLineRepository;
        this.stationRepository = stationRepository;
        this.routeConnectionRepository = routeConnectionRepository;
        this.trainRepository = trainRepository;
    }

    @Transactional
    public void seedIfEmpty() {
        Map<String, MetroLineEntity> linesByCode = seedLinesIfEmpty();
        Map<String, StationEntity> stationsByCode = seedStationsIfEmpty(linesByCode);
        seedRouteConnectionsIfEmpty(linesByCode, stationsByCode);
        seedTrainsIfEmpty(linesByCode);
    }

    private Map<String, MetroLineEntity> seedLinesIfEmpty() {
        if (metroLineRepository.count() == 0) {
            List<MetroLineEntity> lines = List.of(
                    new MetroLineEntity(
                            "BLUE", "Blue Line", "#2563EB",
                            bd("6.00"), bd("2.00"), bd("10.00"), bd("36.00")),
                    new MetroLineEntity(
                            "RED", "Red Line", "#DC2626",
                            bd("6.00"), bd("2.00"), bd("10.00"), bd("34.00"))
            );
            metroLineRepository.saveAll(lines);
            log.info("Seeded {} metro_lines records.", lines.size());
        }
        return metroLineRepository.findAllByOrderByIdAsc().stream()
                .collect(Collectors.toMap(MetroLineEntity::getCode, Function.identity()));
    }

    private Map<String, StationEntity> seedStationsIfEmpty(Map<String, MetroLineEntity> lines) {
        if (stationRepository.count() == 0) {
            MetroLineEntity blue = lines.get("BLUE");
            MetroLineEntity red = lines.get("RED");
            List<StationEntity> stations = List.of(
                    // Blue Line (BL-01..BL-06)
                    new StationEntity(blue, "BL-01", "Northgate", 1, 250, bd("12.00"), false, null, 95, 110),
                    new StationEntity(blue, "BL-02", "Tech Park", 2, 250, bd("20.00"), false, null, 255, 160),
                    new StationEntity(blue, "BL-03", "Central Interchange", 3, 400, bd("22.00"), true, "HUB_CENTRAL", 420, 235),
                    new StationEntity(blue, "BL-04", "City Hall", 4, 250, bd("16.00"), false, null, 575, 195),
                    new StationEntity(blue, "BL-05", "Riverfront", 5, 250, bd("14.00"), false, null, 690, 145),
                    new StationEntity(blue, "BL-06", "Airport Terminal", 6, 250, bd("18.00"), false, null, 765, 95),
                    // Red Line (RD-01..RD-06)
                    new StationEntity(red, "RD-01", "Westgate", 1, 250, bd("11.00"), false, null, 95, 385),
                    new StationEntity(red, "RD-02", "University", 2, 250, bd("19.00"), false, null, 260, 325),
                    new StationEntity(red, "RD-03", "Central Interchange", 3, 400, bd("21.00"), true, "HUB_CENTRAL", 420, 265),
                    new StationEntity(red, "RD-04", "Market Square", 4, 250, bd("17.00"), false, null, 565, 325),
                    new StationEntity(red, "RD-05", "Stadium", 5, 250, bd("15.00"), false, null, 680, 375),
                    new StationEntity(red, "RD-06", "Harbor End", 6, 250, bd("10.00"), false, null, 765, 410)
            );
            stationRepository.saveAll(stations);
            log.info("Seeded {} stations records.", stations.size());
        }
        return stationRepository.findAllWithLineOrderByIdAsc().stream()
                .collect(Collectors.toMap(StationEntity::getStationCode, Function.identity()));
    }

    private void seedRouteConnectionsIfEmpty(
            Map<String, MetroLineEntity> lines,
            Map<String, StationEntity> stations) {
        if (routeConnectionRepository.count() == 0) {
            MetroLineEntity blue = lines.get("BLUE");
            MetroLineEntity red = lines.get("RED");
            List<RouteConnectionEntity> connections = List.of(
                    // Blue Line tracks
                    new RouteConnectionEntity(blue, stations.get("BL-01"), stations.get("BL-02"), "TRACK", bd("3.00"), bd("1.90"), false),
                    new RouteConnectionEntity(blue, stations.get("BL-02"), stations.get("BL-03"), "TRACK", bd("3.00"), bd("1.80"), false),
                    new RouteConnectionEntity(blue, stations.get("BL-03"), stations.get("BL-04"), "TRACK", bd("3.00"), bd("1.70"), false),
                    new RouteConnectionEntity(blue, stations.get("BL-04"), stations.get("BL-05"), "TRACK", bd("3.00"), bd("2.00"), false),
                    new RouteConnectionEntity(blue, stations.get("BL-05"), stations.get("BL-06"), "TRACK", bd("4.00"), bd("2.50"), false),
                    // Red Line tracks
                    new RouteConnectionEntity(red, stations.get("RD-01"), stations.get("RD-02"), "TRACK", bd("3.00"), bd("1.80"), false),
                    new RouteConnectionEntity(red, stations.get("RD-02"), stations.get("RD-03"), "TRACK", bd("3.00"), bd("1.90"), false),
                    new RouteConnectionEntity(red, stations.get("RD-03"), stations.get("RD-04"), "TRACK", bd("3.00"), bd("1.60"), false),
                    new RouteConnectionEntity(red, stations.get("RD-04"), stations.get("RD-05"), "TRACK", bd("3.00"), bd("1.90"), false),
                    new RouteConnectionEntity(red, stations.get("RD-05"), stations.get("RD-06"), "TRACK", bd("3.00"), bd("2.10"), false),
                    // Central Interchange cross-line transfer link
                    new RouteConnectionEntity(null, stations.get("BL-03"), stations.get("RD-03"), "TRANSFER", bd("2.00"), bd("0.20"), false)
            );
            routeConnectionRepository.saveAll(connections);
            log.info("Seeded {} route_connections records.", connections.size());
        }
    }

    private void seedTrainsIfEmpty(Map<String, MetroLineEntity> lines) {
        if (trainRepository.count() == 0) {
            MetroLineEntity blue = lines.get("BLUE");
            MetroLineEntity red = lines.get("RED");
            List<TrainEntity> trains = List.of(
                    new TrainEntity("B-01", blue, 300, false, "ACTIVE", BigDecimal.ZERO, BigDecimal.ZERO),
                    new TrainEntity("B-02", blue, 300, false, "ACTIVE", BigDecimal.ZERO, BigDecimal.ZERO),
                    new TrainEntity("B-03", blue, 300, false, "ACTIVE", BigDecimal.ZERO, BigDecimal.ZERO),
                    new TrainEntity("B-04", blue, 300, false, "ACTIVE", BigDecimal.ZERO, BigDecimal.ZERO),
                    new TrainEntity("B-05", blue, 300, false, "ACTIVE", BigDecimal.ZERO, BigDecimal.ZERO),
                    new TrainEntity("SP-01", blue, 300, true, "STANDBY", BigDecimal.ZERO, BigDecimal.ZERO),
                    new TrainEntity("R-01", red, 300, false, "ACTIVE", BigDecimal.ZERO, BigDecimal.ZERO),
                    new TrainEntity("R-02", red, 300, false, "ACTIVE", BigDecimal.ZERO, BigDecimal.ZERO),
                    new TrainEntity("R-03", red, 300, false, "ACTIVE", BigDecimal.ZERO, BigDecimal.ZERO),
                    new TrainEntity("R-04", red, 300, false, "ACTIVE", BigDecimal.ZERO, BigDecimal.ZERO),
                    new TrainEntity("R-05", red, 300, false, "ACTIVE", BigDecimal.ZERO, BigDecimal.ZERO),
                    new TrainEntity("SP-02", red, 300, true, "STANDBY", BigDecimal.ZERO, BigDecimal.ZERO)
            );
            trainRepository.saveAll(trains);
            log.info("Seeded {} trains records.", trains.size());
        }
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
