package com.metrointelligence.repository;

import com.metrointelligence.entity.OptimizationResultEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OptimizationResultRepository extends JpaRepository<OptimizationResultEntity, Long> {
    List<OptimizationResultEntity> findByRunIdOrderByCreatedAtDesc(Long runId);
}
