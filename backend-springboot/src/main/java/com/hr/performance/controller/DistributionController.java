package com.hr.performance.controller;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.dto.DistributionCheckResult;
import com.hr.performance.entity.GradeDistributionRule;
import com.hr.performance.service.PerformanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name = "强制分布规则", description = "等级分布规则配置与校准")
public class DistributionController {

    @Autowired
    private PerformanceService performanceService;

    @GetMapping("/distribution-rules")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "获取分布规则")
    public ResponseEntity<ApiResponse<List<GradeDistributionRule>>> getRules(
            @RequestParam(required = false) Integer cycleId) {
        return ResponseEntity.ok(performanceService.getDistributionRules(cycleId));
    }

    @PostMapping("/distribution-rules")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "保存分布规则")
    public ResponseEntity<ApiResponse<List<GradeDistributionRule>>> saveRules(
            @RequestParam(required = false) Integer cycleId,
            @RequestBody List<Map<String, Object>> rules) {
        return ResponseEntity.ok(performanceService.saveDistributionRules(cycleId, rules));
    }

    @GetMapping("/results/distribution-check")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER')")
    @Operation(summary = "校验结果分布")
    public ResponseEntity<ApiResponse<List<DistributionCheckResult>>> checkDistribution(
            @RequestParam(required = false) Integer cycleId) {
        return ResponseEntity.ok(performanceService.checkDistribution(cycleId));
    }
}
