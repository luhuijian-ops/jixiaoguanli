package com.hr.performance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "performance_goals")
@Data
public class PerformanceGoal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "cycleId", nullable = false)
    private Integer cycleId;

    @Column(name = "employeeId", nullable = false)
    private Integer employeeId;

    @Column(nullable = false)
    private String title;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private Double weight;

    @Column(name = "targetValue", length = 500)
    private String targetValue;

    @Column(name = "actualValue", length = 500)
    private String actualValue;

    @Column(name = "selfScore")
    private Double selfScore;

    @Column(name = "managerScore")
    private Double managerScore;

    @Column(name = "parentGoalId")
    private Integer parentGoalId;

    @Column(name = "progress")
    private Integer progress = 0;

    @Column(nullable = false, length = 20)
    private String status = "DRAFT";

    @Column(name = "source", nullable = false, length = 20, columnDefinition = "VARCHAR(20) DEFAULT 'TEMPLATE'")
    private String source = "TEMPLATE";

    @Column(name = "templateItemId")
    private Integer templateItemId;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "cycleId", insertable = false, updatable = false)
    @JsonIgnore
    private PerformanceCycle cycle;

    @ManyToOne
    @JoinColumn(name = "employeeId", insertable = false, updatable = false)
    private Employee employee;

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
