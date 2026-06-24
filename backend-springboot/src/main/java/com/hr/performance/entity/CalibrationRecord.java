package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "calibration_records",
    uniqueConstraints = @UniqueConstraint(columnNames = {"meetingId", "employeeId"}))
@Data
public class CalibrationRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "meetingId", nullable = false)
    private Integer meetingId;

    @Column(name = "employeeId", nullable = false)
    private Integer employeeId;

    @Column(name = "originalGrade", length = 5)
    private String originalGrade;

    @Column(name = "calibratedGrade", length = 5)
    private String calibratedGrade;

    @Column(name = "originalScore")
    private Double originalScore;

    @Column(name = "calibratedScore")
    private Double calibratedScore;

    @Column(length = 1000)
    private String reason;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}