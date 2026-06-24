package com.hr.performance.controller;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.dto.TalentGridItem;
import com.hr.performance.dto.TurnoverRiskItem;
import com.hr.performance.entity.Employee;
import com.hr.performance.repository.EmployeeRepository;
import com.hr.performance.service.PerformanceService;
import com.hr.performance.service.PermissionService;
import com.hr.performance.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analysis")
@Tag(name = "数据分析", description = "人才九宫格、趋势分析、离职风险预警")
public class AnalysisController {

    @Autowired private PerformanceService perfService;
    @Autowired private EmployeeRepository empRepo;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private PermissionService permissionService;

    private Integer getCurrentEmployeeId(String auth) {
        Integer userId = jwtUtil.getUserId(auth.substring(7));
        return empRepo.findByUserId(userId).map(Employee::getId).orElse(null);
    }

    private boolean canViewEmployee(String auth, Integer employeeId) {
        return permissionService.canViewEmployee(jwtUtil.getUserId(auth.substring(7)),
                jwtUtil.getRole(auth.substring(7)), employeeId);
    }

    @GetMapping("/talent-grid")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER')")
    @Operation(summary = "人才九宫格")
    public ResponseEntity<ApiResponse<List<TalentGridItem>>> getTalentGrid(
            @RequestParam(required = false) Integer departmentId,
            @RequestHeader("Authorization") String auth) {
        String role = jwtUtil.getRole(auth.substring(7));
        Integer userId = jwtUtil.getUserId(auth.substring(7));
        return ResponseEntity.ok(perfService.getTalentGrid(departmentId, userId, role));
    }

    @GetMapping("/trends/{employeeId}")
    @Operation(summary = "个人趋势分析")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPersonalTrendAnalysis(
            @PathVariable Integer employeeId,
            @RequestHeader("Authorization") String auth) {
        if (!canViewEmployee(auth, employeeId)) {
            return ResponseEntity.ok(ApiResponse.fail("无权查看该员工的趋势分析"));
        }
        return ResponseEntity.ok(perfService.getPersonalTrendAnalysis(employeeId));
    }

    @GetMapping("/turnover-risks")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER')")
    @Operation(summary = "离职风险预警")
    public ResponseEntity<ApiResponse<List<TurnoverRiskItem>>> getTurnoverRisks(
            @RequestParam(required = false) Integer departmentId,
            @RequestHeader("Authorization") String auth) {
        String role = jwtUtil.getRole(auth.substring(7));
        Integer userId = jwtUtil.getUserId(auth.substring(7));
        return ResponseEntity.ok(perfService.getTurnoverRisks(departmentId, userId, role));
    }
}
