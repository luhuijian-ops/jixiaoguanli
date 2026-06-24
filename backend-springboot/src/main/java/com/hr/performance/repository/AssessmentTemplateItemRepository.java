package com.hr.performance.repository;

import com.hr.performance.entity.AssessmentTemplateItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssessmentTemplateItemRepository extends JpaRepository<AssessmentTemplateItem, Integer> {
    List<AssessmentTemplateItem> findByTemplateId(Integer templateId);
}
