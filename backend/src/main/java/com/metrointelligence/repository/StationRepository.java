package com.metrointelligence.repository;

import com.metrointelligence.entity.StationEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StationRepository extends JpaRepository<StationEntity, Long> {
    Optional<StationEntity> findByStationCode(String stationCode);

    @Query("SELECT s FROM StationEntity s JOIN FETCH s.line ORDER BY s.id ASC")
    List<StationEntity> findAllWithLineOrderByIdAsc();

    List<StationEntity> findByLineCodeOrderBySequenceOrderAsc(String lineCode);
}
