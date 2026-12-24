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
        name = "optimization_results",
        indexes = {
                @Index(name = "idx_opt_run_status", columnList = "run_id, status")
        }
)
public class OptimizationResultEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "run_id", nullable = false)
    private SimulationRunEntity run;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "line_id", nullable = false)
    private MetroLineEntity line;

    @Column(name = "tick", nullable = false)
    private Integer tick;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "trigger_reason", nullable = false, length = 64)
    private String triggerReason;

    @Column(name = "current_headway_min", nullable = false, precision = 5, scale = 2)
    private BigDecimal currentHeadwayMin;

    @Column(name = "recommended_headway_min", nullable = false, precision = 5, scale = 2)
    private BigDecimal recommendedHeadwayMin;

    @Column(name = "standby_trains_to_deploy", nullable = false)
    private Integer standbyTrainsToDeploy = 0;

    @Column(name = "cost_score_before", nullable = false, precision = 10, scale = 3)
    private BigDecimal costScoreBefore;

    @Column(name = "cost_score_after", nullable = false, precision = 10, scale = 3)
    private BigDecimal costScoreAfter;

    @Column(name = "before_avg_wait_min", nullable = false, precision = 6, scale = 2)
    private BigDecimal beforeAvgWaitMin;

    @Column(name = "after_avg_wait_min", nullable = false, precision = 6, scale = 2)
    private BigDecimal afterAvgWaitMin;

    @Column(name = "before_max_load_pct", nullable = false, precision = 6, scale = 2)
    private BigDecimal beforeMaxLoadPct;

    @Column(name = "after_max_load_pct", nullable = false, precision = 6, scale = 2)
    private BigDecimal afterMaxLoadPct;

    @Column(name = "before_denied_boardings", nullable = false)
    private Integer beforeDeniedBoardings;

    @Column(name = "after_denied_boardings", nullable = false)
    private Integer afterDeniedBoardings;

    @Column(name = "action_summary", nullable = false, length = 255)
    private String actionSummary;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "rationale_json")
    private String rationaleJson;

    @Column(name = "applied_at")
    private Instant appliedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public OptimizationResultEntity() {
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

    public MetroLineEntity getLine() {
        return line;
    }

    public void setLine(MetroLineEntity line) {
        this.line = line;
    }

    public Integer getTick() {
        return tick;
    }

    public void setTick(Integer tick) {
        this.tick = tick;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getTriggerReason() {
        return triggerReason;
    }

    public void setTriggerReason(String triggerReason) {
        this.triggerReason = triggerReason;
    }

    public BigDecimal getCurrentHeadwayMin() {
        return currentHeadwayMin;
    }

    public void setCurrentHeadwayMin(BigDecimal currentHeadwayMin) {
        this.currentHeadwayMin = currentHeadwayMin;
    }

    public BigDecimal getRecommendedHeadwayMin() {
        return recommendedHeadwayMin;
    }

    public void setRecommendedHeadwayMin(BigDecimal recommendedHeadwayMin) {
        this.recommendedHeadwayMin = recommendedHeadwayMin;
    }

    public Integer getStandbyTrainsToDeploy() {
        return standbyTrainsToDeploy;
    }

    public void setStandbyTrainsToDeploy(Integer standbyTrainsToDeploy) {
        this.standbyTrainsToDeploy = standbyTrainsToDeploy;
    }

    public BigDecimal getCostScoreBefore() {
        return costScoreBefore;
    }

    public void setCostScoreBefore(BigDecimal costScoreBefore) {
        this.costScoreBefore = costScoreBefore;
    }

    public BigDecimal getCostScoreAfter() {
        return costScoreAfter;
    }

    public void setCostScoreAfter(BigDecimal costScoreAfter) {
        this.costScoreAfter = costScoreAfter;
    }

    public BigDecimal getBeforeAvgWaitMin() {
        return beforeAvgWaitMin;
    }

    public void setBeforeAvgWaitMin(BigDecimal beforeAvgWaitMin) {
        this.beforeAvgWaitMin = beforeAvgWaitMin;
    }

    public BigDecimal getAfterAvgWaitMin() {
        return afterAvgWaitMin;
    }

    public void setAfterAvgWaitMin(BigDecimal afterAvgWaitMin) {
        this.afterAvgWaitMin = afterAvgWaitMin;
    }

    public BigDecimal getBeforeMaxLoadPct() {
        return beforeMaxLoadPct;
    }

    public void setBeforeMaxLoadPct(BigDecimal beforeMaxLoadPct) {
        this.beforeMaxLoadPct = beforeMaxLoadPct;
    }

    public BigDecimal getAfterMaxLoadPct() {
        return afterMaxLoadPct;
    }

    public void setAfterMaxLoadPct(BigDecimal afterMaxLoadPct) {
        this.afterMaxLoadPct = afterMaxLoadPct;
    }

    public Integer getBeforeDeniedBoardings() {
        return beforeDeniedBoardings;
    }

    public void setBeforeDeniedBoardings(Integer beforeDeniedBoardings) {
        this.beforeDeniedBoardings = beforeDeniedBoardings;
    }

    public Integer getAfterDeniedBoardings() {
        return afterDeniedBoardings;
    }

    public void setAfterDeniedBoardings(Integer afterDeniedBoardings) {
        this.afterDeniedBoardings = afterDeniedBoardings;
    }

    public String getActionSummary() {
        return actionSummary;
    }

    public void setActionSummary(String actionSummary) {
        this.actionSummary = actionSummary;
    }

    public String getRationaleJson() {
        return rationaleJson;
    }

    public void setRationaleJson(String rationaleJson) {
        this.rationaleJson = rationaleJson;
    }

    public Instant getAppliedAt() {
        return appliedAt;
    }

    public void setAppliedAt(Instant appliedAt) {
        this.appliedAt = appliedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
