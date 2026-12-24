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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

@Entity
@Table(
        name = "train_positions",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_train_pos_run_train_tick", columnNames = {"run_id", "train_id", "tick"})
        },
        indexes = {
                @Index(name = "idx_train_pos_run_tick", columnList = "run_id, tick")
        }
)
public class TrainPositionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "run_id", nullable = false)
    private SimulationRunEntity run;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "train_id", nullable = false)
    private TrainEntity train;

    @Column(name = "tick", nullable = false)
    private Integer tick;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "current_station_id", nullable = false)
    private StationEntity currentStation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "next_station_id")
    private StationEntity nextStation;

    @Column(name = "direction", nullable = false, length = 10)
    private String direction;

    @Column(name = "progress_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal progressPct = BigDecimal.ZERO;

    @Column(name = "onboard_passengers", nullable = false)
    private Integer onboardPassengers = 0;

    @Column(name = "load_factor_pct", nullable = false, precision = 6, scale = 2)
    private BigDecimal loadFactorPct = BigDecimal.ZERO;

    @Column(name = "delay_min", nullable = false, precision = 5, scale = 2)
    private BigDecimal delayMin = BigDecimal.ZERO;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "dwell_remaining_ticks", nullable = false)
    private Integer dwellRemainingTicks = 0;

    public TrainPositionEntity() {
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

    public TrainEntity getTrain() {
        return train;
    }

    public void setTrain(TrainEntity train) {
        this.train = train;
    }

    public Integer getTick() {
        return tick;
    }

    public void setTick(Integer tick) {
        this.tick = tick;
    }

    public StationEntity getCurrentStation() {
        return currentStation;
    }

    public void setCurrentStation(StationEntity currentStation) {
        this.currentStation = currentStation;
    }

    public StationEntity getNextStation() {
        return nextStation;
    }

    public void setNextStation(StationEntity nextStation) {
        this.nextStation = nextStation;
    }

    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }

    public BigDecimal getProgressPct() {
        return progressPct;
    }

    public void setProgressPct(BigDecimal progressPct) {
        this.progressPct = progressPct;
    }

    public Integer getOnboardPassengers() {
        return onboardPassengers;
    }

    public void setOnboardPassengers(Integer onboardPassengers) {
        this.onboardPassengers = onboardPassengers;
    }

    public BigDecimal getLoadFactorPct() {
        return loadFactorPct;
    }

    public void setLoadFactorPct(BigDecimal loadFactorPct) {
        this.loadFactorPct = loadFactorPct;
    }

    public BigDecimal getDelayMin() {
        return delayMin;
    }

    public void setDelayMin(BigDecimal delayMin) {
        this.delayMin = delayMin;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getDwellRemainingTicks() {
        return dwellRemainingTicks;
    }

    public void setDwellRemainingTicks(Integer dwellRemainingTicks) {
        this.dwellRemainingTicks = dwellRemainingTicks;
    }
}
