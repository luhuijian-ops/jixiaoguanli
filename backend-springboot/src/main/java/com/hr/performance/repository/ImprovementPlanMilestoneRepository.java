package com.hr.performance.repository;

import com.hr.performance.entity.ImprovementPlanMilestone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ImprovementPlanMilestoneRepository extends JpaRepository<ImprovementPlanMilestone, Integer> {

    List<ImprovementPlanMilestone> findByPlanId(Integer planId);
}
