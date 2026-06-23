package com.hr.performance.repository;

import com.hr.performance.entity.Evaluation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EvaluationRepository extends JpaRepository<Evaluation, Integer> {
    List<Evaluation> findByCycleId(Integer cycleId);
    List<Evaluation> findByEvaluateeId(Integer evaluateeId);
    List<Evaluation> findByEvaluatorId(Integer evaluatorId);
    Optional<Evaluation> findByEvaluateeIdAndEvaluatorIdAndCycleIdAndType(Integer evaluateeId, Integer evaluatorId, Integer cycleId, String type);
    long countByCycleIdAndEvaluateeIdAndType(Integer cycleId, Integer evaluateeId, String type);
}
