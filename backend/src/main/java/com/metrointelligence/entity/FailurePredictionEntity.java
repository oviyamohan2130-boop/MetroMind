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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
        name = "failure_predictions",
        indexes = {
                @Index(name = "idx_pred_run_tick", columnList = "run_id, tick")
        }
)
public class FailurePredictionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "run_id", nullable = false)
    private SimulationRunEntity run;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "train_id", nullable = false)
    private TrainEntity train;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "telemetry_id", nullable = false)
    private TrainTelemetryEntity telemetry;

    @Column(name = "tick", nullable = false)
    private Integer tick;

    @Column(name = "failure_probability", nullable = false, precision = 5, scale = 4)
    private BigDecimal failureProbability;

    @Column(name = "risk_level", nullable = false, length = 10)
    private String riskLevel;

    @Column(name = "model_source", nullable = false, length = 20)
    private String modelSource;

    @Column(name = "model_version", nullable = false, length = 32)
    private String modelVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "top_factors_json")
    private String topFactorsJson;

    @Column(name = "predicted_at", nullable = false, updatable = false)
    private Instant predictedAt;

    public FailurePredictionEntity() {
    }

    @PrePersist
    void onCreate() {
        if (this.predictedAt == null) {
            this.predictedAt = Instant.now();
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

    public TrainTelemetryEntity getTelemetry() {
        return telemetry;
    }

    public void setTelemetry(TrainTelemetryEntity telemetry) {
        this.telemetry = telemetry;
    }

    public Integer getTick() {
        return tick;
    }

    public void setTick(Integer tick) {
        this.tick = tick;
    }

    public BigDecimal getFailureProbability() {
        return failureProbability;
    }

    public void setFailureProbability(BigDecimal failureProbability) {
        this.failureProbability = failureProbability;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(String riskLevel) {
        this.riskLevel = riskLevel;
    }

    public String getModelSource() {
        return modelSource;
    }

    public void setModelSource(String modelSource) {
        this.modelSource = modelSource;
    }

    public String getModelVersion() {
        return modelVersion;
    }

    public void setModelVersion(String modelVersion) {
        this.modelVersion = modelVersion;
    }

    public String getTopFactorsJson() {
        return topFactorsJson;
    }

    public void setTopFactorsJson(String topFactorsJson) {
        this.topFactorsJson = topFactorsJson;
    }

    public Instant getPredictedAt() {
        return predictedAt;
    }
}
