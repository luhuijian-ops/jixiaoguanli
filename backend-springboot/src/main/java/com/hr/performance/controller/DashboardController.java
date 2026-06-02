package com.hr.performance.controller;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired private DashboardService dashboardService;

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStats() {
        return ResponseEntity.ok(dashboardService.getStats());
    }

    @GetMapping("/departments")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getDeptStats(@RequestParam(required = false) Integer cycleId) {
        return ResponseEntity.ok(dashboardService.getDeptStats(cycleId));
    }

    @GetMapping("/grades")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> getGradeDistribution(@RequestParam(required = false) Integer cycleId) {
        return ResponseEntity.ok(dashboardService.getGradeDistribution(cycleId));
    }

    @GetMapping("/activities")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getActivities() {
        return ResponseEntity.ok(dashboardService.getActivities());
    }
}
