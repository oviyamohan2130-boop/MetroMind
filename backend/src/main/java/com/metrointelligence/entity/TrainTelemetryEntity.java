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
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "train_telemetry",
        indexes = {
                @Index(name = "idx_telemetry_run_train_tick", columnList = "run_id, train_id, tick")
        }
)
public class TrainTelemetryEntity {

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

    @Column(name = "motor_temp_c", nullable = false, precision = 6, scale = 2)
    private BigDecimal motorTempC;

    @Column(name = "brake_pressure_bar", nullable = false, precision = 5, scale = 2)
    private BigDecimal brakePressureBar;

    @Column(name = "vibration_mm_s", nullable = false, precision = 5, scale = 2)
    private BigDecimal vibrationMmS;

    @Column(name = "door_fault_count", nullable = false)
    private Integer doorFaultCount = 0;

    @Column(name = "mileage_km", nullable = false, precision = 10, scale = 2)
    private BigDecimal mileageKm;

    @Column(name = "hours_since_maintenance", nullable = false, precision = 8, scale = 2)
    private BigDecimal hoursSinceMaintenance;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    public TrainTelemetryEntity() {
    }

    @PrePersist
    void onCreate() {
        if (this.recordedAt == null) {
            this.recordedAt = Instant.now();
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

    public BigDecimal getMotorTempC() {
        return motorTempC;
    }

    public void setMotorTempC(BigDecimal motorTempC) {
        this.motorTempC = motorTempC;
    }

    public BigDecimal getBrakePressureBar() {
        return brakePressureBar;
    }

    public void setBrakePressureBar(BigDecimal brakePressureBar) {
        this.brakePressureBar = brakePressureBar;
    }

    public BigDecimal getVibrationMmS() {
        return vibrationMmS;
    }

    public void setVibrationMmS(BigDecimal vibrationMmS) {
        this.vibrationMmS = vibrationMmS;
    }

    public Integer getDoorFaultCount() {
        return doorFaultCount;
    }

    public void setDoorFaultCount(Integer doorFaultCount) {
        this.doorFaultCount = doorFaultCount;
    }

    public BigDecimal getMileageKm() {
        return mileageKm;
    }

    public void setMileageKm(BigDecimal mileageKm) {
        this.mileageKm = mileageKm;
    }

    public BigDecimal getHoursSinceMaintenance() {
        return hoursSinceMaintenance;
    }

    public void setHoursSinceMaintenance(BigDecimal hoursSinceMaintenance) {
        this.hoursSinceMaintenance = hoursSinceMaintenance;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
