package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "improvement_plan_milestones")
@Data
public class ImprovementPlanMilestone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "planId", nullable = false)
    private Integer planId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 1000)
    private String description;

    @Column(name = "dueDate")
    private LocalDateTime dueDate;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "completedAt")
    private LocalDateTime completedAt;

    @Column(length = 1000)
    private String comment;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "planId", insertable = false, updatable = false)
    private ImprovementPlan plan;

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
