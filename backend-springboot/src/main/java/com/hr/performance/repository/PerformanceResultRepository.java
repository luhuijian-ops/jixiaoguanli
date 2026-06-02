package com.hr.performance.repository;

import com.hr.performance.entity.PerformanceResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PerformanceResultRepository extends JpaRepository<PerformanceResult, Integer> {
    List<PerformanceResult> findByCycleId(Integer cycleId);
    List<PerformanceResult> findByEmployeeId(Integer employeeId);
    Optional<PerformanceResult> findByEmployeeIdAndCycleId(Integer employeeId, Integer cycleId);
}
