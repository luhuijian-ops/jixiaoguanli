package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "workflow_instances",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_workflow_instance_type_key_status",
                columnNames = {"workflowType", "businessKey", "status"}))
@Data
public class WorkflowInstance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "workflowDefinitionId", nullable = false)
    private Integer workflowDefinitionId;

    @Column(name = "workflowType", nullable = false, length = 50)
    private String workflowType;

    @Column(name = "businessKey", nullable = false, length = 191)
    private String businessKey;

    @Column(name = "businessTitle", length = 500)
    private String businessTitle;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "currentSequence")
    private Integer currentSequence = 1;

    @Column(name = "startedBy", nullable = false)
    private Integer startedBy;

    @Column(name = "startedAt", updatable = false)
    private LocalDateTime startedAt = LocalDateTime.now();

    @Column(name = "completedAt")
    private LocalDateTime completedAt;

    @Column(name = "contextJson", length = 2000)
    private String contextJson;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Version
    private Integer version = 0;

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
