package com.metrointelligence.repository;

import com.metrointelligence.entity.TrainPositionEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainPositionRepository extends JpaRepository<TrainPositionEntity, Long> {
    List<TrainPositionEntity> findByRunIdAndTickOrderByIdAsc(Long runId, Integer tick);
}
