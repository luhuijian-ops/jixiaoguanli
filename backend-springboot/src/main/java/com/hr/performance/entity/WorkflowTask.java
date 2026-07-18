package com.hr.performance.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "workflow_tasks")
@Data
public class WorkflowTask {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "workflowInstanceId", nullable = false)
    private Integer workflowInstanceId;

    @Column(name = "workflowNodeId", nullable = false)
    private Integer workflowNodeId;

    @Column(nullable = false)
    private Integer sequence;

    @Column(name = "assigneeId", nullable = false)
    private Integer assigneeId;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(length = 2000)
    private String comment;

    @Column(name = "actedAt")
    private LocalDateTime actedAt;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Version
    private Integer version = 0;

    @ManyToOne
    @JoinColumn(name = "workflowInstanceId", insertable = false, updatable = false)
    @JsonIgnoreProperties({"tasks"})
    private WorkflowInstance instance;

    @ManyToOne
    @JoinColumn(name = "workflowNodeId", insertable = false, updatable = false)
    @JsonIgnoreProperties({"definition"})
    private WorkflowNode node;

    @ManyToOne
    @JoinColumn(name = "assigneeId", insertable = false, updatable = false)
    @JsonIgnoreProperties({"employee", "password"})
    private User assignee;

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
