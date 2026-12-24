package com.metrointelligence.repository;

import com.metrointelligence.entity.MetroLineEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MetroLineRepository extends JpaRepository<MetroLineEntity, Long> {
    Optional<MetroLineEntity> findByCode(String code);

    List<MetroLineEntity> findAllByOrderByIdAsc();
}
