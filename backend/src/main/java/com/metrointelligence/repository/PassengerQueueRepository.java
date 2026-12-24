package com.metrointelligence.repository;

import com.metrointelligence.entity.PassengerQueueEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PassengerQueueRepository extends JpaRepository<PassengerQueueEntity, Long> {
    List<PassengerQueueEntity> findByRunIdAndTickOrderByStationIdAsc(Long runId, Integer tick);

    List<PassengerQueueEntity> findByRunIdAndStationIdOrderByTickAsc(Long runId, Long stationId);
}
