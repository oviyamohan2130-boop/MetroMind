package com.metrointelligence.repository;

import com.metrointelligence.entity.SimulationRunEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SimulationRunRepository extends JpaRepository<SimulationRunEntity, Long> {
    List<SimulationRunEntity> findAllByOrderByCreatedAtDesc();
}
