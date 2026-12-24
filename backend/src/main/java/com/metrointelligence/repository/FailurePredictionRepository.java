package com.metrointelligence.repository;

import com.metrointelligence.entity.FailurePredictionEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FailurePredictionRepository extends JpaRepository<FailurePredictionEntity, Long> {
    List<FailurePredictionEntity> findByRunIdAndTickOrderByTrainIdAsc(Long runId, Integer tick);

    List<FailurePredictionEntity> findByRunIdOrderByTickAsc(Long runId);
}
