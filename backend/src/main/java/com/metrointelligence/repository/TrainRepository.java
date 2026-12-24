package com.metrointelligence.repository;

import com.metrointelligence.entity.TrainEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TrainRepository extends JpaRepository<TrainEntity, Long> {
    Optional<TrainEntity> findByTrainCode(String trainCode);

    @Query("SELECT t FROM TrainEntity t JOIN FETCH t.line ORDER BY t.id ASC")
    List<TrainEntity> findAllWithLineOrderByIdAsc();

    List<TrainEntity> findByLineCodeOrderByIdAsc(String lineCode);
}
