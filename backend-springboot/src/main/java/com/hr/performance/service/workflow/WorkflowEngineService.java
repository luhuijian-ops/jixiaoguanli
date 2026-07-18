package com.hr.performance.service.workflow;

import com.hr.performance.dto.WorkflowTaskActionResult;
import com.hr.performance.entity.*;
import com.hr.performance.repository.*;
import com.hr.performance.service.AuditLogService;
import com.hr.performance.service.ExtensionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class WorkflowEngineService {

    private static final Logger log = LoggerFactory.getLogger(WorkflowEngineService.class);

    @Autowired private WorkflowDefinitionRepository definitionRepo;
    @Autowired private WorkflowNodeRepository nodeRepo;
    @Autowired private WorkflowInstanceRepository instanceRepo;
    @Autowired private WorkflowTaskRepository taskRepo;
    @Autowired private WorkflowAssigneeResolver assigneeResolver;
    @Autowired private ExtensionService extensionService;
    @Autowired private AuditLogService auditLogService;
    @Autowired private UserRepository userRepo;
    @Autowired private EmployeeRepository empRepo;
    @Autowired private ApplicationEventPublisher eventPublisher;

    @Transactional
    public WorkflowInstance startInstance(String workflowType, String businessKey, String businessTitle,
                                          Integer startedBy, Map<String, Object> context) {
        WorkflowDefinition definition = definitionRepo.findByWorkflowTypeAndActiveTrue(workflowType)
                .orElseThrow(() -> new RuntimeException("未找到启用的流程定义：" + workflowType));
        List<WorkflowNode> nodes = nodeRepo.findByWorkflowDefinitionIdOrderBySequenceAsc(definition.getId());
        if (nodes.isEmpty()) {
            throw new RuntimeException("流程定义未配置审批节点");
        }

        instanceRepo.findTopByWorkflowTypeAndBusinessKeyOrderByIdDesc(workflowType, businessKey)
                .filter(i -> "ACTIVE".equals(i.getStatus()))
                .ifPresent(i -> {
                    throw new RuntimeException("该业务已存在进行中的流程实例：instanceId=" + i.getId());
                });

        WorkflowInstance instance = new WorkflowInstance();
        instance.setWorkflowDefinitionId(definition.getId());
        instance.setWorkflowType(workflowType);
        instance.setBusinessKey(businessKey);
        instance.setBusinessTitle(businessTitle);
        instance.setStatus("ACTIVE");
        instance.setCurrentSequence(nodes.get(0).getSequence());
        instance.setStartedBy(startedBy);
        instance.setContextJson(WorkflowContextUtil.toJson(context));
        WorkflowInstance saved = instanceRepo.save(instance);

        createTasksForNode(saved, nodes.get(0), baseEmployeeId(context, startedBy));
        auditLogService.log(startedBy, null, "START_WORKFLOW_INSTANCE",
                "WORKFLOW_INSTANCE", saved.getId(),
                "启动流程 " + workflowType + "，businessKey=" + businessKey, null);
        return saved;
    }

    private void createTasksForNode(WorkflowInstance instance, WorkflowNode node, Integer baseEmployeeId) {
        List<Integer> assigneeIds = assigneeResolver.resolve(
                node.getAssigneeType(), node.getAssigneeValue(), baseEmployeeId);
        if (assigneeIds.isEmpty()) {
            throw new RuntimeException("节点 " + node.getNodeName() + " 未解析到审批人");
        }
        Map<Integer, WorkflowTask> taskMap = new LinkedHashMap<>();
        for (Integer userId : assigneeIds) {
            WorkflowTask task = new WorkflowTask();
            task.setWorkflowInstanceId(instance.getId());
            task.setWorkflowNodeId(node.getId());
            task.setSequence(node.getSequence());
            task.setAssigneeId(userId);
            task.setStatus("PENDING");
            taskMap.put(userId, taskRepo.save(task));
        }
        String title = "您有一条新的" + node.getNodeName();
        String content = instance.getBusinessTitle() != null ? instance.getBusinessTitle() : "请尽快处理";
        for (Map.Entry<Integer, WorkflowTask> entry : taskMap.entrySet()) {
            extensionService.sendNotification(entry.getKey(), "WORKFLOW_TASK", title, content,
                    entry.getValue().getId(), "WORKFLOW_TASK");
        }
    }

    @Transactional
    public WorkflowTaskActionResult approve(Integer taskId, Integer actorUserId, String comment) {
        WorkflowTask task = taskRepo.findById(taskId)
                .orElseThrow(() -> new RuntimeException("审批任务不存在"));
        if (!"PENDING".equals(task.getStatus())) {
            throw new RuntimeException("任务已处理");
        }
        if (!task.getAssigneeId().equals(actorUserId)) {
            throw new RuntimeException("无权处理该任务");
        }
        WorkflowInstance instance = instanceRepo.findById(task.getWorkflowInstanceId())
                .orElseThrow(() -> new RuntimeException("流程实例不存在"));
        if (!"ACTIVE".equals(instance.getStatus())) {
            throw new RuntimeException("流程实例已结束");
        }
        WorkflowNode node = nodeRepo.findById(task.getWorkflowNodeId())
                .orElseThrow(() -> new RuntimeException("流程节点不存在"));

        task.setStatus("APPROVED");
        task.setComment(comment);
        task.setActedAt(LocalDateTime.now());
        taskRepo.save(task);

        auditLogService.log(actorUserId, null, "APPROVE_WORKFLOW_TASK",
                "WORKFLOW_TASK", task.getId(),
                "审批通过任务 " + task.getId() + "，instanceId=" + instance.getId() +
                        "，node=" + node.getNodeName(), null);

        int required = node.getRequiredApprovals() != null ? node.getRequiredApprovals() : 1;
        long approvedCount = taskRepo.findByWorkflowInstanceIdOrderBySequenceAsc(instance.getId()).stream()
                .filter(t -> t.getSequence().equals(node.getSequence()) && "APPROVED".equals(t.getStatus()))
                .count();

        WorkflowTaskActionResult result = new WorkflowTaskActionResult();
        result.setTaskId(task.getId());
        result.setTaskStatus("APPROVED");

        if (approvedCount < required) {
            result.setInstanceStatus("ACTIVE");
            return result;
        }

        // 取消同一节点其他待办
        List<WorkflowTask> siblings = taskRepo.findByWorkflowInstanceIdAndStatus(instance.getId(), "PENDING");
        for (WorkflowTask t : siblings) {
            if (t.getSequence().equals(node.getSequence()) && !t.getId().equals(task.getId())) {
                t.setStatus("CANCELLED");
                t.setActedAt(LocalDateTime.now());
                taskRepo.save(t);
            }
        }

        // 查找下一节点
        List<WorkflowNode> nodes = nodeRepo.findByWorkflowDefinitionIdOrderBySequenceAsc(instance.getWorkflowDefinitionId());
        WorkflowNode nextNode = null;
        for (WorkflowNode n : nodes) {
            if (n.getSequence() > node.getSequence()) {
                nextNode = n;
                break;
            }
        }

        if (nextNode != null) {
            instance.setCurrentSequence(nextNode.getSequence());
            instanceRepo.save(instance);
            createTasksForNode(instance, nextNode, baseEmployeeId(instance));
            result.setInstanceStatus("ACTIVE");
        } else {
            completeInstance(instance, "APPROVED");
            result.setInstanceStatus("APPROVED");
            log.info("Publishing workflow completed event: instanceId={}", instance.getId());
            eventPublisher.publishEvent(new WorkflowInstanceCompletedEvent(instance, true));
        }
        return result;
    }

    @Transactional
    public WorkflowTaskActionResult reject(Integer taskId, Integer actorUserId, String comment) {
        WorkflowTask task = taskRepo.findById(taskId)
                .orElseThrow(() -> new RuntimeException("审批任务不存在"));
        if (!"PENDING".equals(task.getStatus())) {
            throw new RuntimeException("任务已处理");
        }
        if (!task.getAssigneeId().equals(actorUserId)) {
            throw new RuntimeException("无权处理该任务");
        }
        WorkflowInstance instance = instanceRepo.findById(task.getWorkflowInstanceId())
                .orElseThrow(() -> new RuntimeException("流程实例不存在"));
        if (!"ACTIVE".equals(instance.getStatus())) {
            throw new RuntimeException("流程实例已结束");
        }
        WorkflowNode node = nodeRepo.findById(task.getWorkflowNodeId())
                .orElseThrow(() -> new RuntimeException("流程节点不存在"));
        if (!Boolean.TRUE.equals(node.getAllowReject())) {
            throw new RuntimeException("当前节点不允许驳回");
        }

        task.setStatus("REJECTED");
        task.setComment(comment);
        task.setActedAt(LocalDateTime.now());
        taskRepo.save(task);

        auditLogService.log(actorUserId, null, "REJECT_WORKFLOW_TASK",
                "WORKFLOW_TASK", task.getId(),
                "驳回任务 " + task.getId() + "，instanceId=" + instance.getId() +
                        "，node=" + node.getNodeName(), null);

        List<WorkflowTask> pending = taskRepo.findByWorkflowInstanceIdAndStatus(instance.getId(), "PENDING");
        for (WorkflowTask t : pending) {
            t.setStatus("CANCELLED");
            t.setActedAt(LocalDateTime.now());
            taskRepo.save(t);
        }

        completeInstance(instance, "REJECTED");
        eventPublisher.publishEvent(new WorkflowInstanceCompletedEvent(instance, false));

        return new WorkflowTaskActionResult(task.getId(), "REJECTED", "REJECTED");
    }

    private void completeInstance(WorkflowInstance instance, String status) {
        instance.setStatus(status);
        instance.setCompletedAt(LocalDateTime.now());
        instanceRepo.save(instance);
    }

    private Integer baseEmployeeId(WorkflowInstance instance) {
        Map<String, Object> context = WorkflowContextUtil.fromJson(instance.getContextJson());
        return baseEmployeeId(context, instance.getStartedBy());
    }

    private Integer baseEmployeeId(Map<String, Object> context, Integer startedBy) {
        if (context.get("employeeId") instanceof Number n) {
            return n.intValue();
        }
        return empRepo.findByUserId(startedBy).map(Employee::getId).orElse(null);
    }

    public WorkflowInstance getInstance(Integer id) {
        return instanceRepo.findById(id).orElse(null);
    }

    public List<WorkflowTask> getInstanceTasks(Integer instanceId) {
        return taskRepo.findByWorkflowInstanceIdOrderBySequenceAsc(instanceId);
    }

    public List<WorkflowInstance> getInstancesByBusinessKey(String workflowType, String businessKey) {
        return instanceRepo.findByWorkflowTypeAndBusinessKeyOrderByIdDesc(workflowType, businessKey);
    }
}
