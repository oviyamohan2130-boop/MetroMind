package com.metrointelligence.service;

import com.metrointelligence.dto.MetroLineDto;
import com.metrointelligence.dto.NetworkResponse;
import com.metrointelligence.dto.NetworkTrainDto;
import com.metrointelligence.dto.RouteConnectionDto;
import com.metrointelligence.dto.StationDto;
import com.metrointelligence.entity.MetroLineEntity;
import com.metrointelligence.entity.RouteConnectionEntity;
import com.metrointelligence.entity.StationEntity;
import com.metrointelligence.entity.TrainEntity;
import com.metrointelligence.repository.MetroLineRepository;
import com.metrointelligence.repository.RouteConnectionRepository;
import com.metrointelligence.repository.StationRepository;
import com.metrointelligence.repository.TrainRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Retrieves static metro network topology from MySQL via Spring Data JPA repositories
 * and maps entities strictly to DTO records matching docs/API_CONTRACTS.md.
 */
@Service
public class NetworkService {

    private final MetroLineRepository metroLineRepository;
    private final StationRepository stationRepository;
    private final RouteConnectionRepository routeConnectionRepository;
    private final TrainRepository trainRepository;

    public NetworkService(
            MetroLineRepository metroLineRepository,
            StationRepository stationRepository,
            RouteConnectionRepository routeConnectionRepository,
            TrainRepository trainRepository) {
        this.metroLineRepository = metroLineRepository;
        this.stationRepository = stationRepository;
        this.routeConnectionRepository = routeConnectionRepository;
        this.trainRepository = trainRepository;
    }

    @Transactional(readOnly = true)
    public NetworkResponse getNetwork() {
        List<MetroLineDto> lines = metroLineRepository.findAllByOrderByIdAsc().stream()
                .map(this::toLineDto)
                .toList();

        List<StationDto> stations = stationRepository.findAllWithLineOrderByIdAsc().stream()
                .map(this::toStationDto)
                .toList();

        List<RouteConnectionDto> routeConnections =
                routeConnectionRepository.findAllWithStationsOrderByIdAsc().stream()
                        .map(this::toRouteConnectionDto)
                        .toList();

        List<NetworkTrainDto> trains = trainRepository.findAllWithLineOrderByIdAsc().stream()
                .map(this::toTrainDto)
                .toList();

        return new NetworkResponse(lines, stations, routeConnections, trains);
    }

    private MetroLineDto toLineDto(MetroLineEntity entity) {
        return new MetroLineDto(
                entity.getId(),
                entity.getCode(),
                entity.getName(),
                entity.getColorHex(),
                entity.getBaseHeadwayMin().doubleValue(),
                entity.getMinHeadwayMin().doubleValue(),
                entity.getMaxHeadwayMin().doubleValue(),
                entity.getRoundTripMin().doubleValue()
        );
    }

    private StationDto toStationDto(StationEntity entity) {
        return new StationDto(
                entity.getId(),
                entity.getLine().getId(),
                entity.getLine().getCode(),
                entity.getStationCode(),
                entity.getName(),
                entity.getSequenceOrder(),
                entity.getPlatformCapacity(),
                entity.getBaseArrivalRate().doubleValue(),
                entity.getIsInterchange(),
                entity.getInterchangeGroup(),
                entity.getMapX(),
                entity.getMapY()
        );
    }

    private RouteConnectionDto toRouteConnectionDto(RouteConnectionEntity entity) {
        return new RouteConnectionDto(
                entity.getId(),
                entity.getLine() != null ? entity.getLine().getCode() : null,
                entity.getFromStation().getStationCode(),
                entity.getToStation().getStationCode(),
                entity.getConnectionType(),
                entity.getTravelTimeMin().doubleValue(),
                entity.getDistanceKm().doubleValue(),
                entity.getIsBlocked()
        );
    }

    private NetworkTrainDto toTrainDto(TrainEntity entity) {
        return new NetworkTrainDto(
                entity.getId(),
                entity.getTrainCode(),
                entity.getLine().getCode(),
                entity.getCapacity(),
                entity.getIsStandby(),
                entity.getDefaultStatus()
        );
    }
}
