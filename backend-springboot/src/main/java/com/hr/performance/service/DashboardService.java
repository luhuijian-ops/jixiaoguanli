package com.hr.performance.service;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.entity.Department;
import com.hr.performance.entity.PerformanceResult;
import com.hr.performance.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class DashboardService {

    @Autowired private EmployeeRepository empRepo;
    @Autowired private DepartmentRepository deptRepo;
    @Autowired private PerformanceCycleRepository cycleRepo;
    @Autowired private PerformanceResultRepository resultRepo;
    @Autowired private PerformanceGoalRepository goalRepo;
    @Autowired private EvaluationRepository evalRepo;

    public ApiResponse<Map<String, Object>> getStats() {
        Map<String, Object> map = new HashMap<>();
        map.put("totalEmployees", empRepo.count());
        map.put("totalDepartments", deptRepo.count());
        map.put("activeCycles", cycleRepo.countByStatusIn(List.of("ACTIVE", "APPROVED")));
        map.put("completedCycles", cycleRepo.countByStatus("COMPLETED"));
        return ApiResponse.ok(map);
    }

    public ApiResponse<List<Map<String, Object>>> getDeptStats(Integer cycleId) {
        List<Department> depts = deptRepo.findAll();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Department d : depts) {
            List<Double> scores = new ArrayList<>();
            for (var e : d.getEmployees()) {
                if (cycleId != null) {
                    var r = resultRepo.findByEmployeeIdAndCycleId(e.getId(), cycleId);
                    r.ifPresent(res -> scores.add(res.getTotalScore()));
                } else {
                    var rs = resultRepo.findByEmployeeId(e.getId());
                    if (!rs.isEmpty()) scores.add(rs.get(0).getTotalScore());
                }
            }
            double avg = scores.isEmpty() ? 0 : Math.round(scores.stream().mapToDouble(Double::doubleValue).average().orElse(0) * 100.0) / 100.0;
            Map<String, Object> item = new HashMap<>();
            item.put("departmentId", d.getId());
            item.put("departmentName", d.getName());
            item.put("employeeCount", d.getEmployees() != null ? d.getEmployees().size() : 0);
            item.put("avgScore", avg);
            result.add(item);
        }
        return ApiResponse.ok(result);
    }

    public ApiResponse<Map<String, Integer>> getGradeDistribution(Integer cycleId) {
        List<PerformanceResult> list = cycleId != null ? resultRepo.findByCycleId(cycleId) : resultRepo.findAll();
        Map<String, Integer> dist = new HashMap<>();
        dist.put("A", 0); dist.put("B", 0); dist.put("C", 0); dist.put("D", 0); dist.put("E", 0);
        for (PerformanceResult r : list) {
            dist.merge(r.getGrade(), 1, Integer::sum);
        }
        return ApiResponse.ok(dist);
    }

    public ApiResponse<Map<String, Object>> getActivities() {
        Map<String, Object> map = new HashMap<>();
        map.put("recentGoals", goalRepo.findAll().stream().sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt())).limit(5).toList());
        map.put("recentEvaluations", evalRepo.findAll().stream().sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt())).limit(5).toList());
        map.put("recentResults", resultRepo.findAll().stream().sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt())).limit(5).toList());
        return ApiResponse.ok(map);
    }
}
