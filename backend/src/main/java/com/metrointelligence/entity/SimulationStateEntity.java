package com.metrointelligence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "simulation_states",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_sim_states_run_tick", columnNames = {"run_id", "tick"})
        },
        indexes = {
                @Index(name = "idx_sim_states_run_tick", columnList = "run_id, tick")
        }
)
public class SimulationStateEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "run_id", nullable = false)
    private SimulationRunEntity run;

    @Column(name = "tick", nullable = false)
    private Integer tick;

    @Column(name = "sim_clock_time", nullable = false, length = 5)
    private String simClockTime;

    @Column(name = "scenario", nullable = false, length = 24)
    private String scenario;

    @Column(name = "avg_wait_time_min", nullable = false, precision = 6, scale = 2)
    private BigDecimal avgWaitTimeMin;

    @Column(name = "max_train_load_pct", nullable = false, precision = 6, scale = 2)
    private BigDecimal maxTrainLoadPct;

    @Column(name = "avg_train_load_pct", nullable = false, precision = 6, scale = 2)
    private BigDecimal avgTrainLoadPct;

    @Column(name = "avg_crowding_pct", nullable = false, precision = 6, scale = 2)
    private BigDecimal avgCrowdingPct;

    @Column(name = "total_waiting_passengers", nullable = false)
    private Integer totalWaitingPassengers;

    @Column(name = "denied_boardings_tick", nullable = false)
    private Integer deniedBoardingsTick;

    @Column(name = "denied_boardings_total", nullable = false)
    private Integer deniedBoardingsTotal;

    @Column(name = "active_disruptions", nullable = false)
    private Integer activeDisruptions = 0;

    @Column(name = "high_risk_trains", nullable = false)
    private Integer highRiskTrains = 0;

    @Column(name = "optimization_applied", nullable = false)
    private Boolean optimizationApplied = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public SimulationStateEntity() {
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

    public SimulationRunEntity getRun() {
        return run;
    }

    public void setRun(SimulationRunEntity run) {
        this.run = run;
    }

    public Integer getTick() {
        return tick;
    }

    public void setTick(Integer tick) {
        this.tick = tick;
    }

    public String getSimClockTime() {
        return simClockTime;
    }

    public void setSimClockTime(String simClockTime) {
        this.simClockTime = simClockTime;
    }

    public String getScenario() {
        return scenario;
    }

    public void setScenario(String scenario) {
        this.scenario = scenario;
    }

    public BigDecimal getAvgWaitTimeMin() {
        return avgWaitTimeMin;
    }

    public void setAvgWaitTimeMin(BigDecimal avgWaitTimeMin) {
        this.avgWaitTimeMin = avgWaitTimeMin;
    }

    public BigDecimal getMaxTrainLoadPct() {
        return maxTrainLoadPct;
    }

    public void setMaxTrainLoadPct(BigDecimal maxTrainLoadPct) {
        this.maxTrainLoadPct = maxTrainLoadPct;
    }

    public BigDecimal getAvgTrainLoadPct() {
        return avgTrainLoadPct;
    }

    public void setAvgTrainLoadPct(BigDecimal avgTrainLoadPct) {
        this.avgTrainLoadPct = avgTrainLoadPct;
    }

    public BigDecimal getAvgCrowdingPct() {
        return avgCrowdingPct;
    }

    public void setAvgCrowdingPct(BigDecimal avgCrowdingPct) {
        this.avgCrowdingPct = avgCrowdingPct;
    }

    public Integer getTotalWaitingPassengers() {
        return totalWaitingPassengers;
    }

    public void setTotalWaitingPassengers(Integer totalWaitingPassengers) {
        this.totalWaitingPassengers = totalWaitingPassengers;
    }

    public Integer getDeniedBoardingsTick() {
        return deniedBoardingsTick;
    }

    public void setDeniedBoardingsTick(Integer deniedBoardingsTick) {
        this.deniedBoardingsTick = deniedBoardingsTick;
    }

    public Integer getDeniedBoardingsTotal() {
        return deniedBoardingsTotal;
    }

    public void setDeniedBoardingsTotal(Integer deniedBoardingsTotal) {
        this.deniedBoardingsTotal = deniedBoardingsTotal;
    }

    public Integer getActiveDisruptions() {
        return activeDisruptions;
    }

    public void setActiveDisruptions(Integer activeDisruptions) {
        this.activeDisruptions = activeDisruptions;
    }

    public Integer getHighRiskTrains() {
        return highRiskTrains;
    }

    public void setHighRiskTrains(Integer highRiskTrains) {
        this.highRiskTrains = highRiskTrains;
    }

    public Boolean getOptimizationApplied() {
        return optimizationApplied;
    }

    public void setOptimizationApplied(Boolean optimizationApplied) {
        this.optimizationApplied = optimizationApplied;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
