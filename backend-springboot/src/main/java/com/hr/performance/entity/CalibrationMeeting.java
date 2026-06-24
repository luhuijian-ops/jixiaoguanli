package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "calibration_meetings")
@Data
public class CalibrationMeeting {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "cycleId", nullable = false)
    private Integer cycleId;

    @Column(name = "departmentId")
    private Integer departmentId;

    @Column(nullable = false, length = 191)
    private String title;

    @Column(name = "hostUserId", nullable = false)
    private Integer hostUserId;

    @Column(name = "scheduledAt")
    private LocalDateTime scheduledAt;

    @Column(length = 20)
    private String status = "PLANNED";

    @Column(length = 2000)
    private String notes;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}