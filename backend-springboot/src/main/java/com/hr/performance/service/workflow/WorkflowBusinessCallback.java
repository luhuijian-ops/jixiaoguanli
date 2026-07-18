package com.hr.performance.service.workflow;

import com.hr.performance.entity.WorkflowInstance;

public interface WorkflowBusinessCallback {
    String workflowType();
    void handleApproved(WorkflowInstance instance);
    default void handleRejected(WorkflowInstance instance) {
        // default no-op
    }
}
