package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "evaluation_matrices",
    uniqueConstraints = @UniqueConstraint(columnNames = {"cycleId", "evaluateeId", "evaluatorId", "type"}))
@Data
public class EvaluationMatrix {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "cycleId", nullable = false)
    private Integer cycleId;

    @Column(name = "evaluateeId", nullable = false)
    private Integer evaluateeId;

    @Column(name = "evaluatorId", nullable = false)
    private Integer evaluatorId;

    @Column(nullable = false, length = 20)
    private String type;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "cycleId", insertable = false, updatable = false)
    private PerformanceCycle cycle;

    @ManyToOne
    @JoinColumn(name = "evaluateeId", insertable = false, updatable = false)
    private Employee evaluatee;

    @ManyToOne
    @JoinColumn(name = "evaluatorId", insertable = false, updatable = false)
    private Employee evaluator;
}
