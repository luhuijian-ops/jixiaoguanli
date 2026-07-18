package com.hr.performance.repository;

import com.hr.performance.entity.WorkflowNode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkflowNodeRepository extends JpaRepository<WorkflowNode, Integer> {
    List<WorkflowNode> findByWorkflowDefinitionIdOrderBySequenceAsc(Integer workflowDefinitionId);
    void deleteByWorkflowDefinitionId(Integer workflowDefinitionId);
}
