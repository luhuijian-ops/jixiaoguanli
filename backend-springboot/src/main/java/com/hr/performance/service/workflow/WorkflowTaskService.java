package com.hr.performance.service.workflow;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.dto.WorkflowTaskDetailResult;
import com.hr.performance.entity.WorkflowInstance;
import com.hr.performance.entity.WorkflowNode;
import com.hr.performance.entity.WorkflowTask;
import com.hr.performance.repository.WorkflowInstanceRepository;
import com.hr.performance.repository.WorkflowNodeRepository;
import com.hr.performance.repository.WorkflowTaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class WorkflowTaskService {

    @Autowired private WorkflowTaskRepository taskRepo;
    @Autowired private WorkflowInstanceRepository instanceRepo;
    @Autowired private WorkflowNodeRepository nodeRepo;

    public ApiResponse<List<WorkflowTask>> listMyTasks(Integer userId, String status) {
        String queryStatus = status != null ? status : "PENDING";
        List<WorkflowTask> list = taskRepo.findByAssigneeIdAndStatusOrderByCreatedAtDesc(userId, queryStatus);

        Set<Integer> instanceIds = new HashSet<>();
        Set<Integer> nodeIds = new HashSet<>();
        for (WorkflowTask t : list) {
            instanceIds.add(t.getWorkflowInstanceId());
            nodeIds.add(t.getWorkflowNodeId());
        }

        Map<Integer, WorkflowInstance> instanceMap = instanceIds.isEmpty() ? Map.of() :
                instanceRepo.findAllById(instanceIds).stream()
                        .collect(Collectors.toMap(WorkflowInstance::getId, i -> i));
        Map<Integer, WorkflowNode> nodeMap = nodeIds.isEmpty() ? Map.of() :
                nodeRepo.findAllById(nodeIds).stream()
                        .collect(Collectors.toMap(WorkflowNode::getId, n -> n));

        for (WorkflowTask t : list) {
            t.setInstance(instanceMap.get(t.getWorkflowInstanceId()));
            t.setNode(nodeMap.get(t.getWorkflowNodeId()));
        }
        return ApiResponse.ok(list);
    }

    public ApiResponse<WorkflowTaskDetailResult> getTaskDetail(Integer taskId) {
        WorkflowTask task = taskRepo.findById(taskId)
                .orElseThrow(() -> new RuntimeException("任务不存在"));
        WorkflowInstance instance = instanceRepo.findById(task.getWorkflowInstanceId())
                .orElseThrow(() -> new RuntimeException("流程实例不存在"));
        List<WorkflowTask> history = taskRepo.findByWorkflowInstanceIdOrderBySequenceAsc(instance.getId());
        List<WorkflowNode> nodes = nodeRepo.findByWorkflowDefinitionIdOrderBySequenceAsc(instance.getWorkflowDefinitionId());

        return ApiResponse.ok(new WorkflowTaskDetailResult(task, instance, history, nodes));
    }
}
