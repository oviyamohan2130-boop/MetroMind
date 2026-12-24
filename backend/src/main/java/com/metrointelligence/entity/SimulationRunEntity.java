package com.metrointelligence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "simulation_runs")
public class SimulationRunEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "scenario", nullable = false, length = 24)
    private String scenario;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "current_tick", nullable = false)
    private Integer currentTick = 0;

    @Column(name = "sim_start_time", nullable = false, length = 5)
    private String simStartTime = "08:00";

    @Column(name = "sim_clock_time", nullable = false, length = 5)
    private String simClockTime = "08:00";

    @Column(name = "blue_headway_min", nullable = false, precision = 5, scale = 2)
    private BigDecimal blueHeadwayMin;

    @Column(name = "red_headway_min", nullable = false, precision = 5, scale = 2)
    private BigDecimal redHeadwayMin;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public SimulationRunEntity() {
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getScenario() {
        return scenario;
    }

    public void setScenario(String scenario) {
        this.scenario = scenario;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getCurrentTick() {
        return currentTick;
    }

    public void setCurrentTick(Integer currentTick) {
        this.currentTick = currentTick;
    }

    public String getSimStartTime() {
        return simStartTime;
    }

    public void setSimStartTime(String simStartTime) {
        this.simStartTime = simStartTime;
    }

    public String getSimClockTime() {
        return simClockTime;
    }

    public void setSimClockTime(String simClockTime) {
        this.simClockTime = simClockTime;
    }

    public BigDecimal getBlueHeadwayMin() {
        return blueHeadwayMin;
    }

    public void setBlueHeadwayMin(BigDecimal blueHeadwayMin) {
        this.blueHeadwayMin = blueHeadwayMin;
    }

    public BigDecimal getRedHeadwayMin() {
        return redHeadwayMin;
    }

    public void setRedHeadwayMin(BigDecimal redHeadwayMin) {
        this.redHeadwayMin = redHeadwayMin;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
