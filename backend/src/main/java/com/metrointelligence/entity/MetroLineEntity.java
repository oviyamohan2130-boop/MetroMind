package com.metrointelligence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "metro_lines")
public class MetroLineEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = 16)
    private String code;

    @Column(name = "name", nullable = false, length = 60)
    private String name;

    @Column(name = "color_hex", nullable = false, length = 7)
    private String colorHex;

    @Column(name = "base_headway_min", nullable = false, precision = 5, scale = 2)
    private BigDecimal baseHeadwayMin;

    @Column(name = "min_headway_min", nullable = false, precision = 5, scale = 2)
    private BigDecimal minHeadwayMin;

    @Column(name = "max_headway_min", nullable = false, precision = 5, scale = 2)
    private BigDecimal maxHeadwayMin;

    @Column(name = "round_trip_min", nullable = false, precision = 6, scale = 2)
    private BigDecimal roundTripMin;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public MetroLineEntity() {
    }

    public MetroLineEntity(
            String code,
            String name,
            String colorHex,
            BigDecimal baseHeadwayMin,
            BigDecimal minHeadwayMin,
            BigDecimal maxHeadwayMin,
            BigDecimal roundTripMin) {
        this.code = code;
        this.name = name;
        this.colorHex = colorHex;
        this.baseHeadwayMin = baseHeadwayMin;
        this.minHeadwayMin = minHeadwayMin;
        this.maxHeadwayMin = maxHeadwayMin;
        this.roundTripMin = roundTripMin;
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getColorHex() {
        return colorHex;
    }

    public void setColorHex(String colorHex) {
        this.colorHex = colorHex;
    }

    public BigDecimal getBaseHeadwayMin() {
        return baseHeadwayMin;
    }

    public void setBaseHeadwayMin(BigDecimal baseHeadwayMin) {
        this.baseHeadwayMin = baseHeadwayMin;
    }

    public BigDecimal getMinHeadwayMin() {
        return minHeadwayMin;
    }

    public void setMinHeadwayMin(BigDecimal minHeadwayMin) {
        this.minHeadwayMin = minHeadwayMin;
    }

    public BigDecimal getMaxHeadwayMin() {
        return maxHeadwayMin;
    }

    public void setMaxHeadwayMin(BigDecimal maxHeadwayMin) {
        this.maxHeadwayMin = maxHeadwayMin;
    }

    public BigDecimal getRoundTripMin() {
        return roundTripMin;
    }

    public void setRoundTripMin(BigDecimal roundTripMin) {
        this.roundTripMin = roundTripMin;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
