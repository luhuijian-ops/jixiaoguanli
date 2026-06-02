package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "appeals")
@Data
public class Appeal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "resultId", nullable = false)
    private Integer resultId;

    @Column(name = "employeeId", nullable = false)
    private Integer employeeId;

    @Column(nullable = false, length = 2000)
    private String reason;

    @Column(length = 2000)
    private String evidence;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "handlerId")
    private Integer handlerId;

    @Column(length = 2000)
    private String response;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "resolvedAt")
    private LocalDateTime resolvedAt;

    @ManyToOne
    @JoinColumn(name = "resultId", insertable = false, updatable = false)
    private PerformanceResult result;

    @ManyToOne
    @JoinColumn(name = "employeeId", insertable = false, updatable = false)
    private Employee employee;
}
