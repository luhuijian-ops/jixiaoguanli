package com.hr.performance.repository;

import com.hr.performance.entity.PerformanceGoal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PerformanceGoalRepository extends JpaRepository<PerformanceGoal, Integer> {
    List<PerformanceGoal> findByCycleId(Integer cycleId);
    List<PerformanceGoal> findByEmployeeId(Integer employeeId);
    List<PerformanceGoal> findByCycleIdAndEmployeeId(Integer cycleId, Integer employeeId);
    List<PerformanceGoal> findByParentGoalId(Integer parentGoalId);
    Optional<PerformanceGoal> findByCycleIdAndEmployeeIdAndTitle(Integer cycleId, Integer employeeId, String title);
    List<PerformanceGoal> findByCycleIdAndEmployeeIdAndSource(Integer cycleId, Integer employeeId, String source);
}
