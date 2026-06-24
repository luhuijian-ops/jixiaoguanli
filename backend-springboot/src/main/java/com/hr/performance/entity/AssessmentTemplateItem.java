package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "assessment_template_items")
@Data
public class AssessmentTemplateItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "templateId", nullable = false)
    private Integer templateId;

    @Column(nullable = false, length = 191)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private Double weight;

    @Column(length = 50)
    private String unit;

    @Column(length = 500)
    private String targetValue;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "templateId", insertable = false, updatable = false)
    private AssessmentTemplate template;
}
