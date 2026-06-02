package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "kpi_templates")
@Data
public class KpiTemplate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 191)
    private String name;

    @Column(length = 50)
    private String category;

    @Column(length = 1000)
    private String description;

    @Column(name = "defaultWeight")
    private Double defaultWeight;

    @Column(length = 50)
    private String unit;

    @Column(name = "createdBy")
    private Integer createdBy;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
