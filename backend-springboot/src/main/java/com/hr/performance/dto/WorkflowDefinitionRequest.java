package com.hr.performance.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public class WorkflowDefinitionRequest {

    private Integer id;

    @NotBlank(message = "流程类型不能为空")
    @Size(max = 50, message = "流程类型长度不能超过50")
    private String workflowType;

    @NotBlank(message = "流程名称不能为空")
    @Size(max = 191, message = "流程名称长度不能超过191")
    private String name;

    @Size(max = 500, message = "流程说明长度不能超过500")
    private String description;

    private Boolean active = true;

    @NotEmpty(message = "审批节点不能为空")
    @Valid
    private List<WorkflowNodeRequest> nodes;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getWorkflowType() {
        return workflowType;
    }

    public void setWorkflowType(String workflowType) {
        this.workflowType = workflowType;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public List<WorkflowNodeRequest> getNodes() {
        return nodes;
    }

    public void setNodes(List<WorkflowNodeRequest> nodes) {
        this.nodes = nodes;
    }
}
