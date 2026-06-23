package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
@Data
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "userId")
    private Integer userId;

    @Column(name = "username", length = 100)
    private String username;

    @Column(nullable = false, length = 50)
    private String action;

    @Column(name = "entityType", nullable = false, length = 50)
    private String entityType;

    @Column(name = "entityId")
    private Integer entityId;

    @Column(length = 2000)
    private String details;

    @Column(name = "ipAddress", length = 50)
    private String ipAddress;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
