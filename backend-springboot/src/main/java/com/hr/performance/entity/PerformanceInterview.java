package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "performance_interviews")
@Data
public class PerformanceInterview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "resultId", nullable = false)
    private Integer resultId;

    @Column(name = "employeeId", nullable = false)
    private Integer employeeId;

    @Column(name = "cycleId", nullable = false)
    private Integer cycleId;

    @Column(name = "interviewerId")
    private Integer interviewerId;

    @Column(name = "interviewTime")
    private LocalDateTime interviewTime;

    @Column(name = "location", length = 200)
    private String location;

    @Column(name = "content", length = 2000)
    private String content;

    @Column(name = "improvements", length = 2000)
    private String improvements;

    @Column(name = "employeeSignature", length = 200)
    private String employeeSignature;

    @Column(name = "signatureTime")
    private LocalDateTime signatureTime;

    @Column(nullable = false, length = 20)
    private String status = "PLANNED";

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
    @JoinColumn(name = "interviewerId", insertable = false, updatable = false)
    private Employee interviewer;

    @ManyToOne
    @JoinColumn(name = "cycleId", insertable = false, updatable = false)
    private PerformanceCycle cycle;

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
