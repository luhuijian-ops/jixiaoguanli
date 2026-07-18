package com.hr.performance.dto;

public class WorkflowTaskActionResult {

    private Integer taskId;
    private String taskStatus;
    private String instanceStatus;

    public WorkflowTaskActionResult() {
    }

    public WorkflowTaskActionResult(Integer taskId, String taskStatus, String instanceStatus) {
        this.taskId = taskId;
        this.taskStatus = taskStatus;
        this.instanceStatus = instanceStatus;
    }

    public Integer getTaskId() {
        return taskId;
    }

    public void setTaskId(Integer taskId) {
        this.taskId = taskId;
    }

    public String getTaskStatus() {
        return taskStatus;
    }

    public void setTaskStatus(String taskStatus) {
        this.taskStatus = taskStatus;
    }

    public String getInstanceStatus() {
        return instanceStatus;
    }

    public void setInstanceStatus(String instanceStatus) {
        this.instanceStatus = instanceStatus;
    }
}
