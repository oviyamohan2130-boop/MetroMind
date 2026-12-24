package com.metrointelligence.repository;

import com.metrointelligence.entity.AlertEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertRepository extends JpaRepository<AlertEntity, Long> {
    List<AlertEntity> findByRunIdOrderByTickDescIdDesc(Long runId);

    List<AlertEntity> findByRunIdAndAcknowledgedOrderByTickDescIdDesc(Long runId, Boolean acknowledged);

    boolean existsByRunIdAndAlertTypeAndEntityRefAndAcknowledgedFalse(
            Long runId, String alertType, String entityRef);
}
