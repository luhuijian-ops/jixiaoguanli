package com.hr.performance.repository;

import com.hr.performance.entity.Appeal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AppealRepository extends JpaRepository<Appeal, Integer> {
    List<Appeal> findByEmployeeId(Integer employeeId);
    List<Appeal> findByStatus(String status);
}
