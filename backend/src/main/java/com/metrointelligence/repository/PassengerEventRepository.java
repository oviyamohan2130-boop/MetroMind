package com.metrointelligence.repository;

import com.metrointelligence.entity.PassengerEventEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PassengerEventRepository extends JpaRepository<PassengerEventEntity, Long> {
    List<PassengerEventEntity> findByRunIdAndTickOrderByIdAsc(Long runId, Integer tick);
}
