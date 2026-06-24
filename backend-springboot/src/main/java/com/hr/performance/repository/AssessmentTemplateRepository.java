package com.hr.performance.repository;

import com.hr.performance.entity.AssessmentTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssessmentTemplateRepository extends JpaRepository<AssessmentTemplate, Integer> {
    List<AssessmentTemplate> findByApplicablePosition(String applicablePosition);
    List<AssessmentTemplate> findByStatus(String status);
}
