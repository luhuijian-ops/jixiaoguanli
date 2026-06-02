package com.hr.performance.repository;

import com.hr.performance.entity.KpiTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KpiTemplateRepository extends JpaRepository<KpiTemplate, Integer> {
    List<KpiTemplate> findByCategory(String category);
}
