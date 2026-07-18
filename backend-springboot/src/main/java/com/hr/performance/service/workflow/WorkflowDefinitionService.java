package com.hr.performance.service.workflow;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.dto.WorkflowDefinitionRequest;
import com.hr.performance.dto.WorkflowNodeRequest;
import com.hr.performance.entity.WorkflowDefinition;
import com.hr.performance.entity.WorkflowNode;
import com.hr.performance.repository.WorkflowDefinitionRepository;
import com.hr.performance.repository.WorkflowInstanceRepository;
import com.hr.performance.repository.WorkflowNodeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class WorkflowDefinitionService {

    @Autowired private WorkflowDefinitionRepository definitionRepo;
    @Autowired private WorkflowNodeRepository nodeRepo;
    @Autowired private WorkflowInstanceRepository instanceRepo;

    public ApiResponse<List<WorkflowDefinition>> list(String workflowType) {
        List<WorkflowDefinition> list = workflowType != null ?
                definitionRepo.findByWorkflowType(workflowType) : definitionRepo.findAll();
        for (WorkflowDefinition d : list) {
            d.setNodes(nodeRepo.findByWorkflowDefinitionIdOrderBySequenceAsc(d.getId()));
        }
        return ApiResponse.ok(list);
    }

    public ApiResponse<WorkflowDefinition> getById(Integer id) {
        WorkflowDefinition d = definitionRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("流程定义不存在"));
        d.setNodes(nodeRepo.findByWorkflowDefinitionIdOrderBySequenceAsc(id));
        return ApiResponse.ok(d);
    }

    @Transactional
    public ApiResponse<WorkflowDefinition> save(WorkflowDefinitionRequest request) {
        Integer id = request.getId();
        WorkflowDefinition d = id != null ?
                definitionRepo.findById(id).orElseThrow(() -> new RuntimeException("流程定义不存在")) :
                new WorkflowDefinition();

        String workflowType = request.getWorkflowType();
        Boolean active = request.getActive() != null ? request.getActive() : true;

        if (Boolean.TRUE.equals(active)) {
            boolean existsDuplicate = id != null
                    ? definitionRepo.existsByWorkflowTypeAndActiveTrueAndIdNot(workflowType, id)
                    : definitionRepo.existsByWorkflowTypeAndActiveTrue(workflowType);
            if (existsDuplicate) {
                throw new RuntimeException("流程类型 " + workflowType + " 已存在启用的流程定义");
            }
        }

        d.setWorkflowType(workflowType);
        d.setName(request.getName());
        d.setDescription(request.getDescription());
        d.setActive(active);
        WorkflowDefinition saved = definitionRepo.save(d);

        if (id != null && instanceRepo.existsByWorkflowDefinitionIdAndStatus(id, "ACTIVE")) {
            throw new RuntimeException("该流程定义下存在运行中的实例，无法修改节点");
        }

        saveNodes(saved.getId(), request.getNodes());
        saved.setNodes(nodeRepo.findByWorkflowDefinitionIdOrderBySequenceAsc(saved.getId()));
        return ApiResponse.ok(saved, id != null ? "更新成功" : "创建成功");
    }

    private void saveNodes(Integer definitionId, List<WorkflowNodeRequest> items) {
        nodeRepo.deleteByWorkflowDefinitionId(definitionId);
        if (items == null || items.isEmpty()) {
            throw new RuntimeException("审批节点不能为空");
        }
        Set<Integer> sequences = new HashSet<>();
        for (WorkflowNodeRequest item : items) {
            Integer seq = item.getSequence();
            if (!sequences.add(seq)) {
                throw new RuntimeException("节点顺序重复：" + seq);
            }
            WorkflowNode node = new WorkflowNode();
            node.setWorkflowDefinitionId(definitionId);
            node.setNodeKey(item.getNodeKey());
            node.setNodeName(item.getNodeName());
            node.setSequence(seq);
            node.setAssigneeType(item.getAssigneeType());
            node.setAssigneeValue(item.getAssigneeValue());
            if (item.getRequiredApprovals() != null) {
                node.setRequiredApprovals(item.getRequiredApprovals());
            }
            if (item.getAllowReject() != null) {
                node.setAllowReject(item.getAllowReject());
            }
            nodeRepo.save(node);
        }
    }

    @Transactional
    public ApiResponse<Void> delete(Integer id) {
        WorkflowDefinition d = definitionRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("流程定义不存在"));
        if (instanceRepo.existsByWorkflowDefinitionIdAndStatus(id, "ACTIVE")) {
            throw new RuntimeException("该流程定义下存在运行中的实例，无法删除");
        }
        nodeRepo.deleteByWorkflowDefinitionId(id);
        definitionRepo.delete(d);
        return ApiResponse.ok(null, "删除成功");
    }
}
