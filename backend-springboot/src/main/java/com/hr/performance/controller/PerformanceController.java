package com.hr.performance.controller;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.dto.EvaluationProgressDto;
import com.hr.performance.dto.PerformanceArchiveDto;
import com.hr.performance.entity.*;
import com.hr.performance.repository.EmployeeRepository;
import com.hr.performance.service.PerformanceService;
import com.hr.performance.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PerformanceController {

    @Autowired private PerformanceService perfService;
    @Autowired private EmployeeRepository empRepo;
    @Autowired private JwtUtil jwtUtil;

    private Integer getCurrentEmployeeId(String auth) {
        Integer userId = jwtUtil.getUserId(auth.substring(7));
        return empRepo.findByUserId(userId).map(Employee::getId).orElse(null);
    }

    private boolean canViewEmployee(String auth, Integer employeeId) {
        String role = jwtUtil.getRole(auth.substring(7));
        if ("ADMIN".equals(role) || "HR".equals(role)) return true;
        Integer currentEmployeeId = getCurrentEmployeeId(auth);
        if (currentEmployeeId == null) return false;
        if ("EMPLOYEE".equals(role)) return currentEmployeeId.equals(employeeId);
        if ("MANAGER".equals(role)) {
            Employee manager = empRepo.findById(currentEmployeeId).orElse(null);
            Employee target = empRepo.findById(employeeId).orElse(null);
            if (manager == null || target == null) return false;
            return currentEmployeeId.equals(target.getManagerId())
                    || (manager.getManagedDepartment() != null && manager.getManagedDepartment().getId().equals(target.getDepartmentId()));
        }
        return false;
    }

    @GetMapping("/cycles")
    public ResponseEntity<ApiResponse<List<PerformanceCycle>>> listCycles() {
        return ResponseEntity.ok(perfService.listCycles());
    }

    @GetMapping("/cycles/{id}")
    public ResponseEntity<ApiResponse<PerformanceCycle>> getCycle(@PathVariable Integer id) {
        return ResponseEntity.ok(perfService.getCycle(id));
    }

    @PostMapping("/cycles")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<PerformanceCycle>> createCycle(@RequestBody Map<String, Object> body,
                                                          @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(perfService.createCycle(body, jwtUtil.getUserId(auth.substring(7))));
    }

    @PutMapping("/cycles/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<PerformanceCycle>> updateCycle(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(perfService.updateCycle(id, body));
    }

    @PatchMapping("/cycles/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<PerformanceCycle>> updateStatus(@PathVariable Integer id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(perfService.updateStatus(id, body.get("status")));
    }

    @GetMapping("/goals")
    public ResponseEntity<ApiResponse<List<PerformanceGoal>>> listGoals(
            @RequestParam(required = false) Integer cycleId,
            @RequestParam(required = false) Integer employeeId,
            @RequestHeader("Authorization") String auth) {
        String role = jwtUtil.getRole(auth.substring(7));
        if ("EMPLOYEE".equals(role)) {
            employeeId = getCurrentEmployeeId(auth);
            if (employeeId == null) {
                return ResponseEntity.ok(ApiResponse.ok(java.util.Collections.emptyList()));
            }
        }
        return ResponseEntity.ok(perfService.listGoals(cycleId, employeeId));
    }

    @PostMapping("/goals")
    public ResponseEntity<ApiResponse<PerformanceGoal>> createGoal(@RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(perfService.createGoal(body));
    }

    @PutMapping("/goals/{id}")
    public ResponseEntity<ApiResponse<PerformanceGoal>> updateGoal(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(perfService.updateGoal(id, body));
    }

    @GetMapping("/goals/tree")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getGoalTree(@RequestParam(required = false) Integer cycleId) {
        return ResponseEntity.ok(perfService.getGoalTree(cycleId));
    }

    @GetMapping("/evaluations")
    public ResponseEntity<ApiResponse<List<Evaluation>>> listEvaluations(
            @RequestParam(required = false) Integer cycleId,
            @RequestParam(required = false) Integer evaluateeId,
            @RequestParam(required = false) Integer evaluatorId,
            @RequestHeader("Authorization") String auth) {
        String role = jwtUtil.getRole(auth.substring(7));
        if ("EMPLOYEE".equals(role)) {
            evaluateeId = getCurrentEmployeeId(auth);
            if (evaluateeId == null) {
                return ResponseEntity.ok(ApiResponse.ok(java.util.Collections.emptyList()));
            }
        }
        return ResponseEntity.ok(perfService.listEvaluations(cycleId, evaluateeId, evaluatorId));
    }

    @PostMapping("/evaluations")
    public ResponseEntity<ApiResponse<Evaluation>> createEvaluation(@RequestBody Map<String, Object> body,
                                                              @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(perfService.createEvaluation(body, jwtUtil.getUserId(auth.substring(7))));
    }

    @GetMapping("/evaluations/progress")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER')")
    public ResponseEntity<ApiResponse<List<EvaluationProgressDto>>> getEvaluationProgress(
            @RequestParam Integer cycleId,
            @RequestParam(required = false) Integer departmentId) {
        return ResponseEntity.ok(perfService.getEvaluationProgress(cycleId, departmentId));
    }

    @PostMapping("/evaluations/{evaluateeId}/remind")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER')")
    public ResponseEntity<ApiResponse<Void>> remindEvaluator(
            @PathVariable Integer evaluateeId,
            @RequestBody Map<String, Object> body) {
        Integer cycleId = ((Number) body.get("cycleId")).intValue();
        String type = (String) body.get("type");
        return ResponseEntity.ok(perfService.remindEvaluator(evaluateeId, cycleId, type));
    }

    @GetMapping("/results")
    public ResponseEntity<ApiResponse<List<PerformanceResult>>> listResults(
            @RequestParam(required = false) Integer cycleId,
            @RequestParam(required = false) Integer employeeId,
            @RequestHeader("Authorization") String auth) {
        String role = jwtUtil.getRole(auth.substring(7));
        if ("EMPLOYEE".equals(role)) {
            employeeId = getCurrentEmployeeId(auth);
            if (employeeId == null) {
                return ResponseEntity.ok(ApiResponse.ok(java.util.Collections.emptyList()));
            }
        }
        return ResponseEntity.ok(perfService.listResults(cycleId, employeeId));
    }

    // ========== 绩效档案与趋势 ==========

    @GetMapping("/performance-archive/{employeeId}")
    @Operation(summary = "绩效档案")
    public ResponseEntity<ApiResponse<PerformanceArchiveDto>> getPerformanceArchive(
            @PathVariable Integer employeeId,
            @RequestHeader("Authorization") String auth) {
        if (!canViewEmployee(auth, employeeId)) {
            return ResponseEntity.ok(ApiResponse.fail("无权查看该员工的绩效档案"));
        }
        return ResponseEntity.ok(perfService.getPerformanceArchive(employeeId));
    }

    @GetMapping("/performance-archive/{employeeId}/trend")
    @Operation(summary = "绩效趋势")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getPerformanceTrend(
            @PathVariable Integer employeeId,
            @RequestHeader("Authorization") String auth) {
        if (!canViewEmployee(auth, employeeId)) {
            return ResponseEntity.ok(ApiResponse.fail("无权查看该员工的绩效趋势"));
        }
        return ResponseEntity.ok(perfService.getPerformanceTrend(employeeId));
    }
}
