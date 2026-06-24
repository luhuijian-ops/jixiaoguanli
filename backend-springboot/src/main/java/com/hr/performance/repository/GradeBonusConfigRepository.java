package com.hr.performance.repository;

import com.hr.performance.entity.GradeBonusConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GradeBonusConfigRepository extends JpaRepository<GradeBonusConfig, Integer> {
    List<GradeBonusConfig> findByCycleIdIsNull();
    List<GradeBonusConfig> findByCycleId(Integer cycleId);
    Optional<GradeBonusConfig> findByGradeAndCycleId(String grade, Integer cycleId);
}