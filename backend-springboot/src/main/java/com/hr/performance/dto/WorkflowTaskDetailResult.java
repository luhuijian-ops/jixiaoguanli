package com.hr.performance.dto;

import com.hr.performance.entity.WorkflowInstance;
import com.hr.performance.entity.WorkflowNode;
import com.hr.performance.entity.WorkflowTask;

import java.util.List;

public class WorkflowTaskDetailResult {

    private WorkflowTask task;
    private WorkflowInstance instance;
    private List<WorkflowTask> history;
    private List<WorkflowNode> nodes;

    public WorkflowTaskDetailResult() {
    }

    public WorkflowTaskDetailResult(WorkflowTask task, WorkflowInstance instance,
                                    List<WorkflowTask> history, List<WorkflowNode> nodes) {
        this.task = task;
        this.instance = instance;
        this.history = history;
        this.nodes = nodes;
    }

    public WorkflowTask getTask() {
        return task;
    }

    public void setTask(WorkflowTask task) {
        this.task = task;
    }

    public WorkflowInstance getInstance() {
        return instance;
    }

    public void setInstance(WorkflowInstance instance) {
        this.instance = instance;
    }

    public List<WorkflowTask> getHistory() {
        return history;
    }

    public void setHistory(List<WorkflowTask> history) {
        this.history = history;
    }

    public List<WorkflowNode> getNodes() {
        return nodes;
    }

    public void setNodes(List<WorkflowNode> nodes) {
        this.nodes = nodes;
    }
}
