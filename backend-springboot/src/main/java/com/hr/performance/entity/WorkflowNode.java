package com.hr.performance.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "workflow_nodes")
@Data
public class WorkflowNode {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "workflowDefinitionId", nullable = false)
    private Integer workflowDefinitionId;

    @Column(name = "nodeKey", nullable = false, length = 50)
    private String nodeKey;

    @Column(name = "nodeName", nullable = false, length = 191)
    private String nodeName;

    @Column(nullable = false)
    private Integer sequence;

    @Column(name = "assigneeType", nullable = false, length = 20)
    private String assigneeType;

    @Column(name = "assigneeValue", nullable = false, length = 191)
    private String assigneeValue;

    @Column(name = "requiredApprovals")
    private Integer requiredApprovals = 1;

    @Column(name = "allowReject")
    private Boolean allowReject = true;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "workflowDefinitionId", insertable = false, updatable = false)
    @JsonIgnoreProperties({"nodes"})
    private WorkflowDefinition definition;
}
