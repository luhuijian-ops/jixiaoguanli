package com.hr.performance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "performance_cycles")
@Data
public class PerformanceCycle {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 191)
    private String name;

    @Column(name = "startDate", nullable = false)
    private LocalDateTime startDate;

    @Column(name = "endDate", nullable = false)
    private LocalDateTime endDate;

    @Column(name = "reviewStart", nullable = false)
    private LocalDateTime reviewStart;

    @Column(name = "reviewEnd", nullable = false)
    private LocalDateTime reviewEnd;

    @Column(nullable = false, length = 20)
    private String status = "DRAFT";

    @Column(name = "midReviewTriggered")
    private Boolean midReviewTriggered = false;

    @Column(length = 500)
    private String description;

    @Column(name = "createdBy", nullable = false)
    private Integer createdBy;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "createdBy", insertable = false, updatable = false)
    @JsonIgnore
    private User creator;

    @OneToMany(mappedBy = "cycle")
    @JsonIgnore
    private List<PerformanceGoal> goals;

    @OneToMany(mappedBy = "cycle")
    @JsonIgnore
    private List<PerformanceResult> results;

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
