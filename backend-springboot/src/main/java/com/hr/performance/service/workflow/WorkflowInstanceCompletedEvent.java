package com.hr.performance.service.workflow;

import com.hr.performance.entity.WorkflowInstance;

public class WorkflowInstanceCompletedEvent {

    private final WorkflowInstance instance;
    private final boolean approved;

    public WorkflowInstanceCompletedEvent(WorkflowInstance instance, boolean approved) {
        this.instance = instance;
        this.approved = approved;
    }

    public WorkflowInstance getInstance() {
        return instance;
    }

    public boolean isApproved() {
        return approved;
    }
}
