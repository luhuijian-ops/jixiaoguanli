package com.hr.performance.controller;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.entity.*;
import com.hr.performance.service.ExtensionService;
import com.hr.performance.util.JwtUtil;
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
@Tag(name = "扩展功能", description = "指标库、目标变更、评价关系、申诉、通知")
public class ExtensionController {

    @Autowired private ExtensionService extService;
    @Autowired private JwtUtil jwtUtil;

    private Integer getUserId(String auth) {
        return jwtUtil.getUserId(auth.substring(7));
    }

    // ========== 指标库 ==========
    @GetMapping("/kpi-templates")
    @Operation(summary = "指标库列表")
    public ResponseEntity<ApiResponse<List<KpiTemplate>>> listKpiTemplates(@RequestParam(required = false) String category) {
        return ResponseEntity.ok(extService.listKpiTemplates(category));
    }

    @PostMapping("/kpi-templates")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "创建指标模板")
    public ResponseEntity<ApiResponse<KpiTemplate>> createKpiTemplate(@RequestBody Map<String, Object> body,
                                                                      @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(extService.createKpiTemplate(body, getUserId(auth)));
    }

    @DeleteMapping("/kpi-templates/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "删除指标模板")
    public ResponseEntity<ApiResponse<Void>> deleteKpiTemplate(@PathVariable Integer id) {
        return ResponseEntity.ok(extService.deleteKpiTemplate(id));
    }

    // ========== 目标变更申请 ==========
    @GetMapping("/change-requests")
    @Operation(summary = "目标变更申请列表")
    public ResponseEntity<ApiResponse<List<GoalChangeRequest>>> listChangeRequests(
            @RequestParam(required = false) Integer goalId,
            @RequestParam(required = false) Integer requestedBy,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(extService.listChangeRequests(goalId, requestedBy, status));
    }

    @PostMapping("/change-requests")
    @Operation(summary = "提交目标变更申请")
    public ResponseEntity<ApiResponse<GoalChangeRequest>> createChangeRequest(@RequestBody Map<String, Object> body,
                                                                              @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(extService.createChangeRequest(body, getUserId(auth)));
    }

    @PostMapping("/change-requests/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER')")
    @Operation(summary = "审批目标变更申请")
    public ResponseEntity<ApiResponse<GoalChangeRequest>> approveChangeRequest(@PathVariable Integer id,
                                                                               @RequestBody Map<String, Object> body,
                                                                               @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(extService.approveChangeRequest(id, getUserId(auth),
                Boolean.TRUE.equals(body.get("approved")), (String) body.get("response")));
    }

    // ========== 进展跟踪 ==========
    @PatchMapping("/goals/{id}/progress")
    @Operation(summary = "更新目标进展")
    public ResponseEntity<ApiResponse<PerformanceGoal>> updateProgress(@PathVariable Integer id,
                                                                       @RequestBody Map<String, Object> body) {
        Integer progress = body.get("progress") != null ? ((Number) body.get("progress")).intValue() : null;
        return ResponseEntity.ok(extService.updateProgress(id, progress, (String) body.get("actualValue")));
    }

    @GetMapping("/goals/risks")
    @Operation(summary = "风险目标预警")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getRiskGoals(@RequestParam(required = false) Integer cycleId) {
        return ResponseEntity.ok(extService.getRiskGoals(cycleId));
    }

    // ========== 评价关系矩阵 ==========
    @GetMapping("/evaluation-matrices")
    @Operation(summary = "评价关系矩阵列表")
    public ResponseEntity<ApiResponse<List<EvaluationMatrix>>> listMatrices(
            @RequestParam(required = false) Integer cycleId,
            @RequestParam(required = false) Integer evaluateeId) {
        return ResponseEntity.ok(extService.listMatrices(cycleId, evaluateeId));
    }

    @PostMapping("/evaluation-matrices")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "创建评价关系")
    public ResponseEntity<ApiResponse<EvaluationMatrix>> createMatrix(@RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(extService.createMatrix(body));
    }

    @DeleteMapping("/evaluation-matrices/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "删除评价关系")
    public ResponseEntity<ApiResponse<Void>> deleteMatrix(@PathVariable Integer id) {
        return ResponseEntity.ok(extService.deleteMatrix(id));
    }

    // ========== 绩效申诉 ==========
    @GetMapping("/appeals")
    @Operation(summary = "申诉列表")
    public ResponseEntity<ApiResponse<List<Appeal>>> listAppeals(
            @RequestParam(required = false) Integer employeeId,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(extService.listAppeals(employeeId, status));
    }

    @PostMapping("/appeals")
    @Operation(summary = "提交绩效申诉")
    public ResponseEntity<ApiResponse<Appeal>> createAppeal(@RequestBody Map<String, Object> body,
                                                            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(extService.createAppeal(body, getUserId(auth)));
    }

    @PostMapping("/appeals/{id}/handle")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "处理绩效申诉")
    public ResponseEntity<ApiResponse<Appeal>> handleAppeal(@PathVariable Integer id,
                                                            @RequestBody Map<String, Object> body,
                                                            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(extService.handleAppeal(id, getUserId(auth),
                Boolean.TRUE.equals(body.get("accepted")), (String) body.get("response")));
    }

    // ========== 消息通知 ==========
    @GetMapping("/notifications")
    @Operation(summary = "通知列表")
    public ResponseEntity<ApiResponse<List<Notification>>> listNotifications(@RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(extService.listNotifications(getUserId(auth)));
    }

    @GetMapping("/notifications/unread-count")
    @Operation(summary = "未读通知数量")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getUnreadCount(@RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(extService.getUnreadCount(getUserId(auth)));
    }

    @PatchMapping("/notifications/{id}/read")
    @Operation(summary = "标记通知已读")
    public ResponseEntity<ApiResponse<Void>> markRead(@PathVariable Integer id) {
        return ResponseEntity.ok(extService.markRead(id));
    }

    @PatchMapping("/notifications/read-all")
    @Operation(summary = "全部标记已读")
    public ResponseEntity<ApiResponse<Void>> markAllRead(@RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(extService.markAllRead(getUserId(auth)));
    }
}