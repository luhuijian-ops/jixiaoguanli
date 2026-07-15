package com.hr.performance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "performance_results",
    uniqueConstraints = @UniqueConstraint(columnNames = {"employeeId", "cycleId"}))
@Data
public class PerformanceResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "employeeId", nullable = false)
    private Integer employeeId;

    @Column(name = "cycleId", nullable = false)
    private Integer cycleId;

    @Column(name = "totalScore", nullable = false)
    private Double totalScore;

    @Column(name = "selfScore")
    private Double selfScore;

    @Column(name = "superiorScore")
    private Double superiorScore;

    @Column(name = "peerScore")
    private Double peerScore;

    @Column(nullable = false, length = 5)
    private String grade;

    private Integer ranking;

    @Column(length = 2000)
    private String feedback;

    @Column(name = "distributionViolation", length = 500)
    private String distributionViolation;

    @Column(nullable = false, length = 20)
    private String status = "DRAFT";

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "employeeId", insertable = false, updatable = false)
    private Employee employee;

    @ManyToOne
    @JoinColumn(name = "cycleId", insertable = false, updatable = false)
    @JsonIgnore
    private PerformanceCycle cycle;

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
