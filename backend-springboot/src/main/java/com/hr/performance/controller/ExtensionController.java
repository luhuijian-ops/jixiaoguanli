package com.hr.performance.controller;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.entity.*;
import com.hr.performance.repository.EmployeeRepository;
import com.hr.performance.repository.EvaluationRepository;
import com.hr.performance.service.ExtensionService;
import com.hr.performance.service.PermissionService;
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
    @Autowired private EmployeeRepository empRepo;
    @Autowired private EvaluationRepository evaluationRepo;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private PermissionService permissionService;

    private Integer getUserId(String auth) {
        return jwtUtil.getUserId(auth.substring(7));
    }

    private Integer getCurrentEmployeeId(String auth) {
        Integer userId = jwtUtil.getUserId(auth.substring(7));
        return empRepo.findByUserId(userId).map(Employee::getId).orElse(null);
    }

    private String getRole(String auth) {
        return jwtUtil.getRole(auth.substring(7));
    }

    private boolean canViewEmployee(String auth, Integer employeeId) {
        return permissionService.canViewEmployee(getUserId(auth), getRole(auth), employeeId);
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

    // ========== 绩效面谈 ==========

    @GetMapping("/interviews")
    @Operation(summary = "面谈记录列表")
    public ResponseEntity<ApiResponse<List<PerformanceInterview>>> listInterviews(
            @RequestParam(required = false) Integer employeeId,
            @RequestParam(required = false) Integer cycleId,
            @RequestParam(required = false) Integer interviewerId,
            @RequestHeader("Authorization") String auth) {
        String role = getRole(auth);
        if ("EMPLOYEE".equals(role)) {
            employeeId = getCurrentEmployeeId(auth);
            if (employeeId == null) {
                return ResponseEntity.ok(ApiResponse.ok(java.util.Collections.emptyList()));
            }
        }
        return ResponseEntity.ok(extService.listInterviews(employeeId, cycleId, interviewerId));
    }

    @GetMapping("/interviews/{id}")
    @Operation(summary = "面谈记录详情")
    public ResponseEntity<ApiResponse<PerformanceInterview>> getInterview(@PathVariable Integer id,
                                                                          @RequestHeader("Authorization") String auth) {
        ApiResponse<PerformanceInterview> resp = extService.getInterview(id);
        PerformanceInterview interview = resp.getData();
        if (interview == null) return ResponseEntity.ok(resp);
        Integer currentEmployeeId = getCurrentEmployeeId(auth);
        String role = getRole(auth);
        boolean isAdminOrHr = "ADMIN".equals(role) || "HR".equals(role);
        boolean isManager = "MANAGER".equals(role);
        boolean isParticipant = currentEmployeeId != null &&
                (currentEmployeeId.equals(interview.getEmployeeId()) || currentEmployeeId.equals(interview.getInterviewerId()));
        boolean canView = isAdminOrHr || isParticipant ||
                (isManager && canViewEmployee(auth, interview.getEmployeeId()));
        if (!canView) {
            return ResponseEntity.ok(ApiResponse.fail("无权查看该面谈记录"));
        }
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/interviews")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER')")
    @Operation(summary = "创建面谈记录")
    public ResponseEntity<ApiResponse<PerformanceInterview>> createInterview(@RequestBody Map<String, Object> body,
                                                                             @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(extService.createInterview(body, getUserId(auth)));
    }

    @PutMapping("/interviews/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER')")
    @Operation(summary = "更新面谈记录")
    public ResponseEntity<ApiResponse<PerformanceInterview>> updateInterview(@PathVariable Integer id,
                                                                             @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(extService.updateInterview(id, body));
    }

    @PostMapping("/interviews/{id}/sign")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER','EMPLOYEE')")
    @Operation(summary = "员工签字确认面谈")
    public ResponseEntity<ApiResponse<PerformanceInterview>> signInterview(@PathVariable Integer id,
                                                                           @RequestBody Map<String, Object> body,
                                                                           @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(extService.signInterview(id, getCurrentEmployeeId(auth), (String) body.get("signature")));
    }

    // ========== PIP 改进计划 ==========

    @GetMapping("/improvement-plans")
    @Operation(summary = "改进计划列表")
    public ResponseEntity<ApiResponse<List<ImprovementPlan>>> listImprovementPlans(
            @RequestParam(required = false) Integer employeeId,
            @RequestParam(required = false) Integer managerId,
            @RequestParam(required = false) String status,
            @RequestHeader("Authorization") String auth) {
        String role = getRole(auth);
        if ("EMPLOYEE".equals(role)) {
            employeeId = getCurrentEmployeeId(auth);
            if (employeeId == null) {
                return ResponseEntity.ok(ApiResponse.ok(java.util.Collections.emptyList()));
            }
        }
        return ResponseEntity.ok(extService.listImprovementPlans(employeeId, managerId, status));
    }

    @GetMapping("/improvement-plans/{id}")
    @Operation(summary = "改进计划详情")
    public ResponseEntity<ApiResponse<ImprovementPlan>> getImprovementPlan(@PathVariable Integer id,
                                                                             @RequestHeader("Authorization") String auth) {
        ApiResponse<ImprovementPlan> resp = extService.getImprovementPlan(id);
        ImprovementPlan plan = resp.getData();
        if (plan == null) return ResponseEntity.ok(resp);
        Integer currentEmployeeId = getCurrentEmployeeId(auth);
        String role = getRole(auth);
        boolean isAdminOrHr = "ADMIN".equals(role) || "HR".equals(role);
        boolean isParticipant = currentEmployeeId != null &&
                (currentEmployeeId.equals(plan.getEmployeeId()) || currentEmployeeId.equals(plan.getManagerId()));
        boolean canView = isAdminOrHr || isParticipant ||
                ("MANAGER".equals(role) && canViewEmployee(auth, plan.getEmployeeId()));
        if (!canView) {
            return ResponseEntity.ok(ApiResponse.fail("无权查看该改进计划"));
        }
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/improvement-plans")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER')")
    @Operation(summary = "创建改进计划")
    public ResponseEntity<ApiResponse<ImprovementPlan>> createImprovementPlan(@RequestBody Map<String, Object> body,
                                                                              @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(extService.createImprovementPlan(body, getUserId(auth)));
    }

    @PutMapping("/improvement-plans/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER')")
    @Operation(summary = "更新改进计划")
    public ResponseEntity<ApiResponse<ImprovementPlan>> updateImprovementPlan(@PathVariable Integer id,
                                                                              @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(extService.updateImprovementPlan(id, body));
    }

    @PostMapping("/improvement-plans/{id}/milestones")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER')")
    @Operation(summary = "添加里程碑")
    public ResponseEntity<ApiResponse<ImprovementPlanMilestone>> addMilestone(@PathVariable Integer id,
                                                                              @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(extService.addMilestone(id, body));
    }

    @PutMapping("/improvement-plans/milestones/{milestoneId}")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER')")
    @Operation(summary = "更新里程碑")
    public ResponseEntity<ApiResponse<ImprovementPlanMilestone>> updateMilestone(@PathVariable Integer milestoneId,
                                                                                 @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(extService.updateMilestone(milestoneId, body));
    }

    // ========== 匿名评价（功能 #2） ==========

    /**
     * 评价查询列表（按被评人过滤），匿名评价的 reviewer 信息自动脱敏。
     * 评价写入时通过 evaluateeId/evaluatorId/cycleId/type 唯一约束去重；前端提交时可携带 anonymous 字段。
     */
    @GetMapping("/evaluations/by-evaluatee/{evaluateeId}")
    @Operation(summary = "按被评人查询评价（含匿名脱敏）")
    public ResponseEntity<ApiResponse<List<Evaluation>>> listEvaluationsByEvaluatee(
            @PathVariable Integer evaluateeId,
            @RequestHeader("Authorization") String auth) {
        List<Evaluation> list = new java.util.ArrayList<>(
                evaluationRepo.findByEvaluateeId(evaluateeId));
        extService.maskAnonymousEvaluations(list, getUserId(auth), getRole(auth));
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    // ========== 中期回顾提醒（功能 #17） ==========

    @PostMapping("/cycles/{cycleId}/trigger-mid-review")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "手动触发中期回顾通知")
    public ResponseEntity<ApiResponse<Integer>> triggerMidCycleReview(@PathVariable Integer cycleId) {
        return ResponseEntity.ok(extService.triggerMidCycleReview(cycleId));
    }

    @PostMapping("/cycles/auto-trigger-mid-reviews")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "扫描并自动触发所有符合条件周期的中期回顾")
    public ResponseEntity<ApiResponse<Integer>> autoTriggerMidCycleReviews() {
        int n = extService.autoTriggerMidCycleReviews();
        return ResponseEntity.ok(ApiResponse.ok(n, "已自动触发 " + n + " 个周期的中期回顾"));
    }

    // ========== 绩效校准会议（功能 #5） ==========

    @GetMapping("/calibration-meetings")
    @Operation(summary = "校准会议列表")
    public ResponseEntity<ApiResponse<List<CalibrationMeeting>>> listCalibrationMeetings(
            @RequestParam(required = false) Integer cycleId,
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(required = false) Integer hostUserId) {
        return ResponseEntity.ok(extService.listCalibrationMeetings(cycleId, departmentId, hostUserId));
    }

    @PostMapping("/calibration-meetings")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "创建校准会议")
    public ResponseEntity<ApiResponse<CalibrationMeeting>> createCalibrationMeeting(
            @RequestBody Map<String, Object> body,
            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(extService.createCalibrationMeeting(body, getUserId(auth)));
    }

    @PutMapping("/calibration-meetings/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "更新校准会议")
    public ResponseEntity<ApiResponse<CalibrationMeeting>> updateCalibrationMeeting(
            @PathVariable Integer id, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(extService.updateCalibrationMeeting(id, body));
    }

    @GetMapping("/calibration-meetings/{id}/records")
    @Operation(summary = "校准会议明细列表")
    public ResponseEntity<ApiResponse<List<CalibrationRecord>>> listCalibrationRecords(@PathVariable Integer id) {
        return ResponseEntity.ok(extService.listCalibrationRecords(id));
    }

    @PostMapping("/calibration-meetings/{id}/records")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "提交/更新校准记录")
    public ResponseEntity<ApiResponse<CalibrationRecord>> upsertCalibrationRecord(
            @PathVariable Integer id, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(extService.upsertCalibrationRecord(id, body));
    }

    // ========== 奖金 / 调薪关联（功能 #8） ==========

    @GetMapping("/grade-bonus-configs")
    @Operation(summary = "奖金/调薪配置列表（周期配置 + 全局默认合并）")
    public ResponseEntity<ApiResponse<List<GradeBonusConfig>>> listGradeBonusConfigs(
            @RequestParam(required = false) Integer cycleId) {
        return ResponseEntity.ok(extService.listGradeBonusConfigs(cycleId));
    }

    @PostMapping("/grade-bonus-configs")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "保存/更新奖金/调薪配置")
    public ResponseEntity<ApiResponse<GradeBonusConfig>> upsertGradeBonusConfig(@RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(extService.upsertGradeBonusConfig(body));
    }

    @DeleteMapping("/grade-bonus-configs/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "删除奖金/调薪配置")
    public ResponseEntity<ApiResponse<Void>> deleteGradeBonusConfig(@PathVariable Integer id) {
        return ResponseEntity.ok(extService.deleteGradeBonusConfig(id));
    }

    @GetMapping("/compensation/calculate")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER','EMPLOYEE')")
    @Operation(summary = "根据绩效等级计算奖金/调薪预估")
    public ResponseEntity<ApiResponse<Map<String, Object>>> calculateCompensation(
            @RequestParam Integer employeeId,
            @RequestParam Integer cycleId,
            @RequestParam(required = false) Double baseSalary,
            @RequestParam(required = false) Double baseBonus) {
        return ResponseEntity.ok(extService.calculateCompensation(employeeId, cycleId, baseSalary, baseBonus));
    }
}