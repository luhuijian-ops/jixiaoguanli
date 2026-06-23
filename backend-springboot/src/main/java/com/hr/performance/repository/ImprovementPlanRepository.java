package com.hr.performance.repository;

import com.hr.performance.entity.ImprovementPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ImprovementPlanRepository extends JpaRepository<ImprovementPlan, Integer> {

    Optional<ImprovementPlan> findByResultId(Integer resultId);

    List<ImprovementPlan> findByEmployeeId(Integer employeeId);

    List<ImprovementPlan> findByManagerId(Integer managerId);

    List<ImprovementPlan> findByCycleId(Integer cycleId);

    List<ImprovementPlan> findByStatus(String status);
}
