package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "goal_change_requests")
@Data
public class GoalChangeRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "goalId", nullable = false)
    private Integer goalId;

    @Column(name = "changeType", nullable = false, length = 50)
    private String changeType;

    @Column(name = "oldValue", length = 500)
    private String oldValue;

    @Column(name = "newValue", length = 500)
    private String newValue;

    @Column(length = 2000)
    private String reason;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "requestedBy", nullable = false)
    private Integer requestedBy;

    @Column(name = "approvedBy")
    private Integer approvedBy;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "goalId", insertable = false, updatable = false)
    private PerformanceGoal goal;

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
