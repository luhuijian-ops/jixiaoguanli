package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "cycle_templates",
    uniqueConstraints = @UniqueConstraint(columnNames = {"cycleId", "position"}))
@Data
public class CycleTemplate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "cycleId", nullable = false)
    private Integer cycleId;

    @Column(nullable = false, length = 50)
    private String position;

    @Column(name = "templateId", nullable = false)
    private Integer templateId;

    @ManyToOne
    @JoinColumn(name = "cycleId", insertable = false, updatable = false)
    private PerformanceCycle cycle;

    @ManyToOne
    @JoinColumn(name = "templateId", insertable = false, updatable = false)
    private AssessmentTemplate template;
}
