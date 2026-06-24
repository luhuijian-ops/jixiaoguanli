package com.hr.performance.repository;

import com.hr.performance.entity.EvaluationWeightConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EvaluationWeightConfigRepository extends JpaRepository<EvaluationWeightConfig, Integer> {
    Optional<EvaluationWeightConfig> findByCycleId(Integer cycleId);
    Optional<EvaluationWeightConfig> findByCycleIdIsNull();
}
