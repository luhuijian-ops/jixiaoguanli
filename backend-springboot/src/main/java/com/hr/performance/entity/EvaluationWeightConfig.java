package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "evaluation_weight_configs")
@Data
public class EvaluationWeightConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "cycleId")
    private Integer cycleId;

    @Column(name = "selfGoalWeight", nullable = false)
    private Double selfGoalWeight = 0.2;

    @Column(name = "superiorGoalWeight", nullable = false)
    private Double superiorGoalWeight = 0.3;

    @Column(name = "selfEvalWeight", nullable = false)
    private Double selfEvalWeight = 0.1;

    @Column(name = "superiorEvalWeight", nullable = false)
    private Double superiorEvalWeight = 0.2;

    @Column(name = "peerEvalWeight", nullable = false)
    private Double peerEvalWeight = 0.1;

    @Column(name = "subordinateEvalWeight", nullable = false)
    private Double subordinateEvalWeight = 0.1;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isValid() {
        double sum = selfGoalWeight + superiorGoalWeight + selfEvalWeight
                + superiorEvalWeight + peerEvalWeight + subordinateEvalWeight;
        return Math.abs(sum - 1.0) < 0.001;
    }
}
