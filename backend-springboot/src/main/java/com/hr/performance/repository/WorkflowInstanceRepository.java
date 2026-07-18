package com.hr.performance.repository;

import com.hr.performance.entity.WorkflowInstance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WorkflowInstanceRepository extends JpaRepository<WorkflowInstance, Integer> {
    Optional<WorkflowInstance> findTopByWorkflowTypeAndBusinessKeyOrderByIdDesc(String workflowType, String businessKey);
    List<WorkflowInstance> findByWorkflowTypeAndBusinessKeyOrderByIdDesc(String workflowType, String businessKey);
    boolean existsByWorkflowDefinitionIdAndStatus(Integer workflowDefinitionId, String status);
}
