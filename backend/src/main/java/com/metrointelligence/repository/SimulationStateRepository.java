package com.metrointelligence.repository;

import com.metrointelligence.entity.SimulationStateEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SimulationStateRepository extends JpaRepository<SimulationStateEntity, Long> {
    Optional<SimulationStateEntity> findByRunIdAndTick(Long runId, Integer tick);

    List<SimulationStateEntity> findByRunIdOrderByTickAsc(Long runId);
}
