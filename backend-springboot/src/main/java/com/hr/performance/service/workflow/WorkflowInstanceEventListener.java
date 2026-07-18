package com.hr.performance.service.workflow;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class WorkflowInstanceEventListener {

    private static final Logger log = LoggerFactory.getLogger(WorkflowInstanceEventListener.class);

    @Autowired private List<WorkflowBusinessCallback> callbacks;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onCompleted(WorkflowInstanceCompletedEvent event) {
        log.info("Workflow completed event received: instanceId={}, workflowType={}, approved={}",
                event.getInstance().getId(), event.getInstance().getWorkflowType(), event.isApproved());
        for (WorkflowBusinessCallback cb : callbacks) {
            if (cb.workflowType().equals(event.getInstance().getWorkflowType())) {
                try {
                    if (event.isApproved()) {
                        cb.handleApproved(event.getInstance());
                    } else {
                        cb.handleRejected(event.getInstance());
                    }
                    log.info("Workflow callback executed: instanceId={}", event.getInstance().getId());
                } catch (Exception e) {
                    log.error("Workflow callback failed: instanceId={}", event.getInstance().getId(), e);
                    throw e;
                }
                return;
            }
        }
        log.warn("No callback found for workflowType={}", event.getInstance().getWorkflowType());
    }
}
