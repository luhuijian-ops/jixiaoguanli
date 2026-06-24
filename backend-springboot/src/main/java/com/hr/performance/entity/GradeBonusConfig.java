package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "grade_bonus_configs",
    uniqueConstraints = @UniqueConstraint(columnNames = {"grade", "cycleId"}))
@Data
public class GradeBonusConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 5)
    private String grade;

    @Column(name = "cycleId")
    private Integer cycleId;

    @Column(name = "bonusCoefficient", nullable = false)
    private Double bonusCoefficient;

    @Column(name = "salaryAdjustPercent", nullable = false)
    private Double salaryAdjustPercent;

    @Column(length = 500)
    private String description;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}