package com.metrointelligence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

@Entity
@Table(
        name = "route_connections",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_route_edge",
                        columnNames = {"from_station_id", "to_station_id", "connection_type"}
                )
        }
)
public class RouteConnectionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "line_id")
    private MetroLineEntity line;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_station_id", nullable = false)
    private StationEntity fromStation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_station_id", nullable = false)
    private StationEntity toStation;

    @Column(name = "connection_type", nullable = false, length = 16)
    private String connectionType;

    @Column(name = "travel_time_min", nullable = false, precision = 5, scale = 2)
    private BigDecimal travelTimeMin;

    @Column(name = "distance_km", nullable = false, precision = 6, scale = 2)
    private BigDecimal distanceKm = new BigDecimal("1.80");

    @Column(name = "is_blocked", nullable = false)
    private Boolean isBlocked = false;

    public RouteConnectionEntity() {
    }

    public RouteConnectionEntity(
            MetroLineEntity line,
            StationEntity fromStation,
            StationEntity toStation,
            String connectionType,
            BigDecimal travelTimeMin,
            BigDecimal distanceKm,
            Boolean isBlocked) {
        this.line = line;
        this.fromStation = fromStation;
        this.toStation = toStation;
        this.connectionType = connectionType;
        this.travelTimeMin = travelTimeMin;
        this.distanceKm = distanceKm;
        this.isBlocked = isBlocked;
    }

    public Long getId() {
        return id;
    }

    public MetroLineEntity getLine() {
        return line;
    }

    public void setLine(MetroLineEntity line) {
        this.line = line;
    }

    public StationEntity getFromStation() {
        return fromStation;
    }

    public void setFromStation(StationEntity fromStation) {
        this.fromStation = fromStation;
    }

    public StationEntity getToStation() {
        return toStation;
    }

    public void setToStation(StationEntity toStation) {
        this.toStation = toStation;
    }

    public String getConnectionType() {
        return connectionType;
    }

    public void setConnectionType(String connectionType) {
        this.connectionType = connectionType;
    }

    public BigDecimal getTravelTimeMin() {
        return travelTimeMin;
    }

    public void setTravelTimeMin(BigDecimal travelTimeMin) {
        this.travelTimeMin = travelTimeMin;
    }

    public BigDecimal getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(BigDecimal distanceKm) {
        this.distanceKm = distanceKm;
    }

    public Boolean getIsBlocked() {
        return isBlocked;
    }

    public void setIsBlocked(Boolean isBlocked) {
        this.isBlocked = isBlocked;
    }
}
