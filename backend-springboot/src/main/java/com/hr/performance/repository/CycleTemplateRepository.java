package com.hr.performance.repository;

import com.hr.performance.entity.CycleTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CycleTemplateRepository extends JpaRepository<CycleTemplate, Integer> {
    List<CycleTemplate> findByCycleId(Integer cycleId);
    Optional<CycleTemplate> findByCycleIdAndPosition(Integer cycleId, String position);
}
