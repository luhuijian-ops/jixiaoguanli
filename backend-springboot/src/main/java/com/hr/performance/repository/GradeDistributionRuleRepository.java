package com.hr.performance.repository;

import com.hr.performance.entity.GradeDistributionRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GradeDistributionRuleRepository extends JpaRepository<GradeDistributionRule, Integer> {
    List<GradeDistributionRule> findByCycleId(Integer cycleId);
    List<GradeDistributionRule> findByCycleIdIsNull();
}
