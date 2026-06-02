package com.hr.performance.repository;

import com.hr.performance.entity.PerformanceCycle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PerformanceCycleRepository extends JpaRepository<PerformanceCycle, Integer> {
    List<PerformanceCycle> findByStatusIn(List<String> statuses);
    long countByStatusIn(List<String> statuses);
    long countByStatus(String status);
}
