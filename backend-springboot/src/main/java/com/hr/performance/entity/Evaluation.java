package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "evaluations",
    uniqueConstraints = @UniqueConstraint(columnNames = {"evaluateeId", "evaluatorId", "cycleId", "type"}))
@Data
public class Evaluation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "evaluateeId", nullable = false)
    private Integer evaluateeId;

    @Column(name = "evaluatorId", nullable = false)
    private Integer evaluatorId;

    @Column(name = "cycleId", nullable = false)
    private Integer cycleId;

    @Column(nullable = false, length = 20)
    private String type;

    @Column(nullable = false)
    private Double score;

    @Column(length = 2000)
    private String comment;

    @Column(length = 2000)
    private String strengths;

    @Column(length = 2000)
    private String improvements;

    @Column(nullable = false)
    private Boolean anonymous = false;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "evaluateeId", insertable = false, updatable = false)
    private Employee evaluatee;

    @ManyToOne
    @JoinColumn(name = "evaluatorId", insertable = false, updatable = false)
    private User evaluator;

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
