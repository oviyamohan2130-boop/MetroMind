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
        name = "stations",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_station_line_seq", columnNames = {"line_id", "sequence_order"})
        }
)
public class StationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "line_id", nullable = false)
    private MetroLineEntity line;

    @Column(name = "station_code", nullable = false, unique = true, length = 16)
    private String stationCode;

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Column(name = "sequence_order", nullable = false)
    private Integer sequenceOrder;

    @Column(name = "platform_capacity", nullable = false)
    private Integer platformCapacity;

    @Column(name = "base_arrival_rate", nullable = false, precision = 6, scale = 2)
    private BigDecimal baseArrivalRate;

    @Column(name = "is_interchange", nullable = false)
    private Boolean isInterchange = false;

    @Column(name = "interchange_group", length = 32)
    private String interchangeGroup;

    @Column(name = "map_x", nullable = false)
    private Integer mapX;

    @Column(name = "map_y", nullable = false)
    private Integer mapY;

    public StationEntity() {
    }

    public StationEntity(
            MetroLineEntity line,
            String stationCode,
            String name,
            Integer sequenceOrder,
            Integer platformCapacity,
            BigDecimal baseArrivalRate,
            Boolean isInterchange,
            String interchangeGroup,
            Integer mapX,
            Integer mapY) {
        this.line = line;
        this.stationCode = stationCode;
        this.name = name;
        this.sequenceOrder = sequenceOrder;
        this.platformCapacity = platformCapacity;
        this.baseArrivalRate = baseArrivalRate;
        this.isInterchange = isInterchange;
        this.interchangeGroup = interchangeGroup;
        this.mapX = mapX;
        this.mapY = mapY;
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

    public String getStationCode() {
        return stationCode;
    }

    public void setStationCode(String stationCode) {
        this.stationCode = stationCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getSequenceOrder() {
        return sequenceOrder;
    }

    public void setSequenceOrder(Integer sequenceOrder) {
        this.sequenceOrder = sequenceOrder;
    }

    public Integer getPlatformCapacity() {
        return platformCapacity;
    }

    public void setPlatformCapacity(Integer platformCapacity) {
        this.platformCapacity = platformCapacity;
    }

    public BigDecimal getBaseArrivalRate() {
        return baseArrivalRate;
    }

    public void setBaseArrivalRate(BigDecimal baseArrivalRate) {
        this.baseArrivalRate = baseArrivalRate;
    }

    public Boolean getIsInterchange() {
        return isInterchange;
    }

    public void setIsInterchange(Boolean isInterchange) {
        this.isInterchange = isInterchange;
    }

    public String getInterchangeGroup() {
        return interchangeGroup;
    }

    public void setInterchangeGroup(String interchangeGroup) {
        this.interchangeGroup = interchangeGroup;
    }

    public Integer getMapX() {
        return mapX;
    }

    public void setMapX(Integer mapX) {
        this.mapX = mapX;
    }

    public Integer getMapY() {
        return mapY;
    }

    public void setMapY(Integer mapY) {
        this.mapY = mapY;
    }
}
