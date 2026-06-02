package com.hr.performance.controller;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.entity.*;
import com.hr.performance.service.PerformanceService;
import com.hr.performance.util.JwtUtil;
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
    @Autowired private JwtUtil jwtUtil;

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
            @RequestParam(required = false) Integer employeeId) {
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

    @GetMapping("/evaluations")
    public ResponseEntity<ApiResponse<List<Evaluation>>> listEvaluations(
            @RequestParam(required = false) Integer cycleId,
            @RequestParam(required = false) Integer evaluateeId,
            @RequestParam(required = false) Integer evaluatorId) {
        return ResponseEntity.ok(perfService.listEvaluations(cycleId, evaluateeId, evaluatorId));
    }

    @PostMapping("/evaluations")
    public ResponseEntity<ApiResponse<Evaluation>> createEvaluation(@RequestBody Map<String, Object> body,
                                                              @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(perfService.createEvaluation(body, jwtUtil.getUserId(auth.substring(7))));
    }

    @GetMapping("/results")
    public ResponseEntity<ApiResponse<List<PerformanceResult>>> listResults(
            @RequestParam(required = false) Integer cycleId,
            @RequestParam(required = false) Integer employeeId) {
        return ResponseEntity.ok(perfService.listResults(cycleId, employeeId));
    }
}
