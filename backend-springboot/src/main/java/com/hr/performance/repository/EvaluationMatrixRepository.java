package com.hr.performance.repository;

import com.hr.performance.entity.EvaluationMatrix;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EvaluationMatrixRepository extends JpaRepository<EvaluationMatrix, Integer> {
    List<EvaluationMatrix> findByCycleId(Integer cycleId);
    List<EvaluationMatrix> findByEvaluateeId(Integer evaluateeId);
    List<EvaluationMatrix> findByEvaluatorId(Integer evaluatorId);
    Optional<EvaluationMatrix> findByCycleIdAndEvaluateeIdAndEvaluatorIdAndType(Integer cycleId, Integer evaluateeId, Integer evaluatorId, String type);
}
