package com.hr.performance.repository;

import com.hr.performance.entity.WorkReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface WorkReportRepository extends JpaRepository<WorkReport, Integer> {

    List<WorkReport> findByEmployeeIdOrderByReportDateDesc(Integer employeeId);

    List<WorkReport> findByEmployeeIdAndTypeOrderByReportDateDesc(Integer employeeId, String type);

    List<WorkReport> findByGoalIdOrderByReportDateDesc(Integer goalId);

    List<WorkReport> findByCycleIdOrderByReportDateDesc(Integer cycleId);

    List<WorkReport> findByStatusOrderByReportDateDesc(String status);

    @Query("SELECT w FROM WorkReport w WHERE w.employeeId = :employeeId AND w.reportDate BETWEEN :start AND :end ORDER BY w.reportDate DESC")
    List<WorkReport> findByEmployeeIdAndDateRange(
            @Param("employeeId") Integer employeeId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    @Query("SELECT w FROM WorkReport w WHERE w.reportDate BETWEEN :start AND :end ORDER BY w.reportDate DESC")
    List<WorkReport> findByDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
