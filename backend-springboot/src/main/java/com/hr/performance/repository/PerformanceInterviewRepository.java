package com.hr.performance.repository;

import com.hr.performance.entity.PerformanceInterview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PerformanceInterviewRepository extends JpaRepository<PerformanceInterview, Integer> {

    Optional<PerformanceInterview> findByResultId(Integer resultId);

    List<PerformanceInterview> findByEmployeeId(Integer employeeId);

    List<PerformanceInterview> findByInterviewerId(Integer interviewerId);

    List<PerformanceInterview> findByCycleId(Integer cycleId);
}
