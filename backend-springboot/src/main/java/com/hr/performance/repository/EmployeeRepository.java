package com.hr.performance.repository;

import com.hr.performance.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Integer>, JpaSpecificationExecutor<Employee> {
    Optional<Employee> findByUserId(Integer userId);
    Optional<Employee> findByEmployeeNo(String employeeNo);
    boolean existsByEmployeeNo(String employeeNo);
    long countByDepartmentId(Integer departmentId);
    List<Employee> findByManagerId(Integer managerId);
    List<Employee> findByDepartmentId(Integer departmentId);
    List<Employee> findByPosition(String position);
}
