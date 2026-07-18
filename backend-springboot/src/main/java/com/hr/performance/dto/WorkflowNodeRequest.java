package com.hr.performance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class WorkflowNodeRequest {

    @NotBlank(message = "节点编码不能为空")
    @Size(max = 50, message = "节点编码长度不能超过50")
    private String nodeKey;

    @NotBlank(message = "节点名称不能为空")
    @Size(max = 191, message = "节点名称长度不能超过191")
    private String nodeName;

    @NotNull(message = "节点顺序不能为空")
    private Integer sequence;

    @NotBlank(message = "审批人类型不能为空")
    private String assigneeType;

    @NotBlank(message = "审批人值不能为空")
    @Size(max = 100, message = "审批人值长度不能超过100")
    private String assigneeValue;

    private Integer requiredApprovals = 1;

    private Boolean allowReject = true;

    public String getNodeKey() {
        return nodeKey;
    }

    public void setNodeKey(String nodeKey) {
        this.nodeKey = nodeKey;
    }

    public String getNodeName() {
        return nodeName;
    }

    public void setNodeName(String nodeName) {
        this.nodeName = nodeName;
    }

    public Integer getSequence() {
        return sequence;
    }

    public void setSequence(Integer sequence) {
        this.sequence = sequence;
    }

    public String getAssigneeType() {
        return assigneeType;
    }

    public void setAssigneeType(String assigneeType) {
        this.assigneeType = assigneeType;
    }

    public String getAssigneeValue() {
        return assigneeValue;
    }

    public void setAssigneeValue(String assigneeValue) {
        this.assigneeValue = assigneeValue;
    }

    public Integer getRequiredApprovals() {
        return requiredApprovals;
    }

    public void setRequiredApprovals(Integer requiredApprovals) {
        this.requiredApprovals = requiredApprovals;
    }

    public Boolean getAllowReject() {
        return allowReject;
    }

    public void setAllowReject(Boolean allowReject) {
        this.allowReject = allowReject;
    }
}
