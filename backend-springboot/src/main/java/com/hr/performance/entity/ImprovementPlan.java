package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "improvement_plans")
@Data
public class ImprovementPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "resultId", nullable = false)
    private Integer resultId;

    @Column(name = "employeeId", nullable = false)
    private Integer employeeId;

    @Column(name = "cycleId", nullable = false)
    private Integer cycleId;

    @Column(name = "managerId", nullable = false)
    private Integer managerId;

    @Column(name = "startDate", nullable = false)
    private LocalDateTime startDate;

    @Column(name = "endDate", nullable = false)
    private LocalDateTime endDate;

    @Column(nullable = false, length = 20)
    private String status = "IN_PROGRESS";

    @Column(name = "goalDescription", length = 2000)
    private String goalDescription;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "resultId", insertable = false, updatable = false)
    private PerformanceResult result;

    @ManyToOne
    @JoinColumn(name = "employeeId", insertable = false, updatable = false)
    private Employee employee;

    @ManyToOne
    @JoinColumn(name = "managerId", insertable = false, updatable = false)
    private Employee manager;

    @ManyToOne
    @JoinColumn(name = "cycleId", insertable = false, updatable = false)
    private PerformanceCycle cycle;

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<ImprovementPlanMilestone> milestones;

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
