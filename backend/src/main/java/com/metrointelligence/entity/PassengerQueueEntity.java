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
        name = "passenger_queues",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_pq_run_station_tick", columnNames = {"run_id", "station_id", "tick"})
        },
        indexes = {
                @Index(name = "idx_pq_run_tick", columnList = "run_id, tick")
        }
)
public class PassengerQueueEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "run_id", nullable = false)
    private SimulationRunEntity run;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "station_id", nullable = false)
    private StationEntity station;

    @Column(name = "tick", nullable = false)
    private Integer tick;

    @Column(name = "waiting_passengers", nullable = false)
    private Integer waitingPassengers = 0;

    @Column(name = "arrived_this_tick", nullable = false)
    private Integer arrivedThisTick = 0;

    @Column(name = "boarded_this_tick", nullable = false)
    private Integer boardedThisTick = 0;

    @Column(name = "alighted_this_tick", nullable = false)
    private Integer alightedThisTick = 0;

    @Column(name = "denied_boardings", nullable = false)
    private Integer deniedBoardings = 0;

    @Column(name = "crowding_pct", nullable = false, precision = 6, scale = 2)
    private BigDecimal crowdingPct = BigDecimal.ZERO;

    @Column(name = "avg_wait_min", nullable = false, precision = 6, scale = 2)
    private BigDecimal avgWaitMin = BigDecimal.ZERO;

    public PassengerQueueEntity() {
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

    public StationEntity getStation() {
        return station;
    }

    public void setStation(StationEntity station) {
        this.station = station;
    }

    public Integer getTick() {
        return tick;
    }

    public void setTick(Integer tick) {
        this.tick = tick;
    }

    public Integer getWaitingPassengers() {
        return waitingPassengers;
    }

    public void setWaitingPassengers(Integer waitingPassengers) {
        this.waitingPassengers = waitingPassengers;
    }

    public Integer getArrivedThisTick() {
        return arrivedThisTick;
    }

    public void setArrivedThisTick(Integer arrivedThisTick) {
        this.arrivedThisTick = arrivedThisTick;
    }

    public Integer getBoardedThisTick() {
        return boardedThisTick;
    }

    public void setBoardedThisTick(Integer boardedThisTick) {
        this.boardedThisTick = boardedThisTick;
    }

    public Integer getAlightedThisTick() {
        return alightedThisTick;
    }

    public void setAlightedThisTick(Integer alightedThisTick) {
        this.alightedThisTick = alightedThisTick;
    }

    public Integer getDeniedBoardings() {
        return deniedBoardings;
    }

    public void setDeniedBoardings(Integer deniedBoardings) {
        this.deniedBoardings = deniedBoardings;
    }

    public BigDecimal getCrowdingPct() {
        return crowdingPct;
    }

    public void setCrowdingPct(BigDecimal crowdingPct) {
        this.crowdingPct = crowdingPct;
    }

    public BigDecimal getAvgWaitMin() {
        return avgWaitMin;
    }

    public void setAvgWaitMin(BigDecimal avgWaitMin) {
        this.avgWaitMin = avgWaitMin;
    }
}
