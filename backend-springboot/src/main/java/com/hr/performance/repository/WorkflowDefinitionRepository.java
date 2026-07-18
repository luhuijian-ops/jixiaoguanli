package com.hr.performance.repository;

import com.hr.performance.entity.WorkflowDefinition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WorkflowDefinitionRepository extends JpaRepository<WorkflowDefinition, Integer> {
    Optional<WorkflowDefinition> findByWorkflowTypeAndActiveTrue(String workflowType);
    Optional<WorkflowDefinition> findByWorkflowTypeAndActiveTrueAndIdNot(String workflowType, Integer id);
    List<WorkflowDefinition> findByWorkflowType(String workflowType);
    boolean existsByWorkflowTypeAndActiveTrueAndIdNot(String workflowType, Integer id);
    boolean existsByWorkflowTypeAndActiveTrue(String workflowType);
}
