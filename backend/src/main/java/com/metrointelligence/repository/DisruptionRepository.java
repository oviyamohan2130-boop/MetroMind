package com.metrointelligence.repository;

import com.metrointelligence.entity.DisruptionEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DisruptionRepository extends JpaRepository<DisruptionEntity, Long> {
    List<DisruptionEntity> findByRunIdAndIsActiveTrueOrderByTickStartedAsc(Long runId);
}
