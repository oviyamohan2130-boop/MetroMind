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
import java.math.BigDecimal;

@Entity
@Table(name = "trains")
public class TrainEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "train_code", nullable = false, unique = true, length = 16)
    private String trainCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "line_id", nullable = false)
    private MetroLineEntity line;

    @Column(name = "capacity", nullable = false)
    private Integer capacity;

    @Column(name = "is_standby", nullable = false)
    private Boolean isStandby = false;

    @Column(name = "default_status", nullable = false, length = 20)
    private String defaultStatus;

    @Column(name = "base_mileage_km", nullable = false, precision = 10, scale = 2)
    private BigDecimal baseMileageKm = BigDecimal.ZERO;

    @Column(name = "base_hours_since_maint", nullable = false, precision = 8, scale = 2)
    private BigDecimal baseHoursSinceMaint = BigDecimal.ZERO;

    public TrainEntity() {
    }

    public TrainEntity(
            String trainCode,
            MetroLineEntity line,
            Integer capacity,
            Boolean isStandby,
            String defaultStatus,
            BigDecimal baseMileageKm,
            BigDecimal baseHoursSinceMaint) {
        this.trainCode = trainCode;
        this.line = line;
        this.capacity = capacity;
        this.isStandby = isStandby;
        this.defaultStatus = defaultStatus;
        this.baseMileageKm = baseMileageKm;
        this.baseHoursSinceMaint = baseHoursSinceMaint;
    }

    public Long getId() {
        return id;
    }

    public String getTrainCode() {
        return trainCode;
    }

    public void setTrainCode(String trainCode) {
        this.trainCode = trainCode;
    }

    public MetroLineEntity getLine() {
        return line;
    }

    public void setLine(MetroLineEntity line) {
        this.line = line;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public Boolean getIsStandby() {
        return isStandby;
    }

    public void setIsStandby(Boolean isStandby) {
        this.isStandby = isStandby;
    }

    public String getDefaultStatus() {
        return defaultStatus;
    }

    public void setDefaultStatus(String defaultStatus) {
        this.defaultStatus = defaultStatus;
    }

    public BigDecimal getBaseMileageKm() {
        return baseMileageKm;
    }

    public void setBaseMileageKm(BigDecimal baseMileageKm) {
        this.baseMileageKm = baseMileageKm;
    }

    public BigDecimal getBaseHoursSinceMaint() {
        return baseHoursSinceMaint;
    }

    public void setBaseHoursSinceMaint(BigDecimal baseHoursSinceMaint) {
        this.baseHoursSinceMaint = baseHoursSinceMaint;
    }
}
