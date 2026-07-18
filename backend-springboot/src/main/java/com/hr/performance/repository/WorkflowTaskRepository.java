package com.hr.performance.repository;

import com.hr.performance.entity.WorkflowTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkflowTaskRepository extends JpaRepository<WorkflowTask, Integer> {
    List<WorkflowTask> findByAssigneeIdAndStatusOrderByCreatedAtDesc(Integer assigneeId, String status);
    List<WorkflowTask> findByWorkflowInstanceIdOrderBySequenceAsc(Integer workflowInstanceId);
    List<WorkflowTask> findByWorkflowInstanceIdAndStatus(Integer workflowInstanceId, String status);
}
