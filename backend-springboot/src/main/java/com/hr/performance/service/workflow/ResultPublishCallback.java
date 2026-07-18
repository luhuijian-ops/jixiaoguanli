package com.hr.performance.service.workflow;

import com.hr.performance.entity.PerformanceCycle;
import com.hr.performance.entity.WorkflowInstance;
import com.hr.performance.repository.PerformanceCycleRepository;
import com.hr.performance.service.AuditLogService;
import com.hr.performance.service.PerformanceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ResultPublishCallback implements WorkflowBusinessCallback {

    private static final Logger log = LoggerFactory.getLogger(ResultPublishCallback.class);

    @Autowired private PerformanceCycleRepository cycleRepo;
    @Autowired @Lazy private PerformanceService performanceService;
    @Autowired private AuditLogService auditLogService;

    @Override
    public String workflowType() {
        return "RESULT_PUBLISH";
    }

    @Override
    public void handleApproved(WorkflowInstance instance) {
        log.info("ResultPublishCallback.handleApproved called: instanceId={}", instance.getId());
        Map<String, Object> context = WorkflowContextUtil.fromJson(instance.getContextJson());
        Integer cycleId = context.get("cycleId") instanceof Number n ? n.intValue() : null;
        if (cycleId == null) {
            throw new RuntimeException("流程上下文缺少 cycleId");
        }
        PerformanceCycle cycle = cycleRepo.findById(cycleId)
                .orElseThrow(() -> new RuntimeException("考核周期不存在"));
        log.info("Updating cycle status to COMPLETED: cycleId={}", cycleId);
        cycle.setStatus("COMPLETED");
        cycleRepo.save(cycle);
        performanceService.calculateResults(cycleId);
        auditLogService.log(null, null, "WORKFLOW_APPROVED_RESULT_PUBLISH",
                "PERFORMANCE_CYCLE", cycleId,
                "结果发布审批通过，cycleId=" + cycleId + "，instanceId=" + instance.getId(), null);
        log.info("ResultPublishCallback.handleApproved completed: cycleId={}", cycleId);
    }

    @Override
    public void handleRejected(WorkflowInstance instance) {
        Map<String, Object> context = WorkflowContextUtil.fromJson(instance.getContextJson());
        Integer cycleId = context.get("cycleId") instanceof Number n ? n.intValue() : null;
        if (cycleId != null) {
            auditLogService.log(null, null, "WORKFLOW_REJECTED_RESULT_PUBLISH",
                    "PERFORMANCE_CYCLE", cycleId,
                    "结果发布审批被驳回，cycleId=" + cycleId + "，instanceId=" + instance.getId(), null);
        }
    }
}
