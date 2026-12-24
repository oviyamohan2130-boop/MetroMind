package com.metrointelligence.repository;

import com.metrointelligence.entity.RouteConnectionEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RouteConnectionRepository extends JpaRepository<RouteConnectionEntity, Long> {
    @Query("""
            SELECT rc FROM RouteConnectionEntity rc
            LEFT JOIN FETCH rc.line
            JOIN FETCH rc.fromStation
            JOIN FETCH rc.toStation
            ORDER BY rc.id ASC
            """)
    List<RouteConnectionEntity> findAllWithStationsOrderByIdAsc();
}
