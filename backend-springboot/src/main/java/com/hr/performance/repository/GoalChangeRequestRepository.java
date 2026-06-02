package com.hr.performance.repository;

import com.hr.performance.entity.GoalChangeRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GoalChangeRequestRepository extends JpaRepository<GoalChangeRequest, Integer> {
    List<GoalChangeRequest> findByGoalId(Integer goalId);
    List<GoalChangeRequest> findByRequestedBy(Integer requestedBy);
    List<GoalChangeRequest> findByStatus(String status);
}
