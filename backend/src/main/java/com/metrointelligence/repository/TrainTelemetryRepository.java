package com.metrointelligence.repository;

import com.metrointelligence.entity.TrainTelemetryEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainTelemetryRepository extends JpaRepository<TrainTelemetryEntity, Long> {
    List<TrainTelemetryEntity> findByRunIdAndTickOrderByTrainIdAsc(Long runId, Integer tick);
}
