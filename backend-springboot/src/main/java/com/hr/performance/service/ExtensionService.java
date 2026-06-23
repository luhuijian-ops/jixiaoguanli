package com.hr.performance.service;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.entity.*;
import com.hr.performance.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class ExtensionService {

    @Autowired private KpiTemplateRepository kpiTemplateRepo;
    @Autowired private GoalChangeRequestRepository changeRequestRepo;
    @Autowired private EvaluationMatrixRepository matrixRepo;
    @Autowired private AppealRepository appealRepo;
    @Autowired private NotificationRepository notificationRepo;
    @Autowired private PerformanceGoalRepository goalRepo;
    @Autowired private PerformanceResultRepository resultRepo;
    @Autowired private EmployeeRepository empRepo;
    @Autowired private PerformanceCycleRepository cycleRepo;
    @Autowired private AuditLogService auditLogService;

    // ========== 指标库 ==========
    public ApiResponse<List<KpiTemplate>> listKpiTemplates(String category) {
        List<KpiTemplate> list = category != null ? kpiTemplateRepo.findByCategory(category) : kpiTemplateRepo.findAll();
        return ApiResponse.ok(list);
    }

    @Transactional
    public ApiResponse<KpiTemplate> createKpiTemplate(Map<String, Object> body, Integer userId) {
        KpiTemplate t = new KpiTemplate();
        t.setName((String) body.get("name"));
        t.setCategory((String) body.get("category"));
        t.setDescription((String) body.get("description"));
        t.setDefaultWeight(body.get("defaultWeight") != null ? ((Number) body.get("defaultWeight")).doubleValue() : null);
        t.setUnit((String) body.get("unit"));
        t.setCreatedBy(userId);
        return ApiResponse.ok(kpiTemplateRepo.save(t), "创建成功");
    }

    @Transactional
    public ApiResponse<Void> deleteKpiTemplate(Integer id) {
        kpiTemplateRepo.deleteById(id);
        return ApiResponse.ok(null, "删除成功");
    }

    // ========== 目标变更申请 ==========
    public ApiResponse<List<GoalChangeRequest>> listChangeRequests(Integer goalId, Integer requestedBy, String status) {
        List<GoalChangeRequest> list;
        if (goalId != null) list = changeRequestRepo.findByGoalId(goalId);
        else if (requestedBy != null) list = changeRequestRepo.findByRequestedBy(requestedBy);
        else if (status != null) list = changeRequestRepo.findByStatus(status);
        else list = changeRequestRepo.findAll();
        return ApiResponse.ok(list);
    }

    @Transactional
    public ApiResponse<GoalChangeRequest> createChangeRequest(Map<String, Object> body, Integer userId) {
        GoalChangeRequest r = new GoalChangeRequest();
        r.setGoalId(((Number) body.get("goalId")).intValue());
        r.setChangeType((String) body.get("changeType"));
        r.setOldValue((String) body.get("oldValue"));
        r.setNewValue((String) body.get("newValue"));
        r.setReason((String) body.get("reason"));
        r.setRequestedBy(userId);
        return ApiResponse.ok(changeRequestRepo.save(r), "申请已提交");
    }

    @Transactional
    public ApiResponse<GoalChangeRequest> approveChangeRequest(Integer id, Integer approverId, boolean approved, String response) {
        GoalChangeRequest r = changeRequestRepo.findById(id).orElseThrow(() -> new RuntimeException("申请不存在"));
        r.setStatus(approved ? "APPROVED" : "REJECTED");
        r.setApprovedBy(approverId);
        // 如果批准，同步更新目标
        if (approved && r.getGoalId() != null) {
            PerformanceGoal goal = goalRepo.findById(r.getGoalId()).orElse(null);
            if (goal != null) {
                switch (r.getChangeType()) {
                    case "TITLE" -> goal.setTitle(r.getNewValue());
                    case "DESCRIPTION" -> goal.setDescription(r.getNewValue());
                    case "WEIGHT" -> goal.setWeight(Double.valueOf(r.getNewValue()));
                    case "TARGET_VALUE" -> goal.setTargetValue(r.getNewValue());
                }
                goalRepo.save(goal);
            }
        }
        auditLogService.log(approverId, null, "APPROVE_CHANGE_REQUEST", "GOAL_CHANGE_REQUEST", r.getId(),
                (approved ? "批准" : "驳回") + "目标变更申请，goalId=" + r.getGoalId(), null);
        return ApiResponse.ok(changeRequestRepo.save(r), approved ? "已批准" : "已驳回");
    }

    // ========== 进展跟踪 ==========
    @Transactional
    public ApiResponse<PerformanceGoal> updateProgress(Integer id, Integer progress, String actualValue) {
        PerformanceGoal g = goalRepo.findById(id).orElseThrow(() -> new RuntimeException("目标不存在"));
        if (progress != null) {
            g.setProgress(Math.max(0, Math.min(100, progress)));
        }
        if (actualValue != null) {
            g.setActualValue(actualValue);
        }
        return ApiResponse.ok(goalRepo.save(g), "更新成功");
    }

    public ApiResponse<List<Map<String, Object>>> getRiskGoals(Integer cycleId) {
        List<PerformanceGoal> goals = cycleId != null ? goalRepo.findByCycleId(cycleId) : goalRepo.findAll();
        List<Map<String, Object>> risks = new java.util.ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (PerformanceGoal g : goals) {
            // 计算预期进度：如果考核周期已过50%，进度应至少达到40%
            PerformanceCycle cycle = cycleRepo.findById(g.getCycleId()).orElse(null);
            if (cycle == null) continue;
            double totalDays = java.time.Duration.between(cycle.getStartDate(), cycle.getEndDate()).toDays();
            double elapsedDays = java.time.Duration.between(cycle.getStartDate(), now).toDays();
            double expectedProgress = totalDays > 0 ? (elapsedDays / totalDays) * 100 : 0;
            int actualProgress = g.getProgress() != null ? g.getProgress() : 0;
            if (actualProgress < expectedProgress * 0.7) {
                Map<String, Object> map = new java.util.HashMap<>();
                map.put("goal", g);
                map.put("expectedProgress", Math.round(expectedProgress));
                map.put("actualProgress", actualProgress);
                map.put("gap", Math.round(expectedProgress - actualProgress));
                risks.add(map);
            }
        }
        return ApiResponse.ok(risks);
    }

    // ========== 评价关系矩阵 ==========
    public ApiResponse<List<EvaluationMatrix>> listMatrices(Integer cycleId, Integer evaluateeId) {
        List<EvaluationMatrix> list;
        if (cycleId != null && evaluateeId != null) {
            list = matrixRepo.findByCycleId(cycleId).stream().filter(m -> m.getEvaluateeId().equals(evaluateeId)).toList();
        } else if (cycleId != null) list = matrixRepo.findByCycleId(cycleId);
        else if (evaluateeId != null) list = matrixRepo.findByEvaluateeId(evaluateeId);
        else list = matrixRepo.findAll();
        return ApiResponse.ok(list);
    }

    @Transactional
    public ApiResponse<EvaluationMatrix> createMatrix(Map<String, Object> body) {
        Integer cycleId = ((Number) body.get("cycleId")).intValue();
        Integer evaluateeId = ((Number) body.get("evaluateeId")).intValue();
        Integer evaluatorId = ((Number) body.get("evaluatorId")).intValue();
        String type = (String) body.get("type");
        if (matrixRepo.findByCycleIdAndEvaluateeIdAndEvaluatorIdAndType(cycleId, evaluateeId, evaluatorId, type).isPresent()) {
            throw new RuntimeException("该评价关系已存在");
        }
        EvaluationMatrix m = new EvaluationMatrix();
        m.setCycleId(cycleId);
        m.setEvaluateeId(evaluateeId);
        m.setEvaluatorId(evaluatorId);
        m.setType(type);
        return ApiResponse.ok(matrixRepo.save(m), "创建成功");
    }

    @Transactional
    public ApiResponse<Void> deleteMatrix(Integer id) {
        matrixRepo.deleteById(id);
        return ApiResponse.ok(null, "删除成功");
    }

    // ========== 绩效申诉 ==========
    public ApiResponse<List<Appeal>> listAppeals(Integer employeeId, String status) {
        List<Appeal> list;
        if (employeeId != null) list = appealRepo.findByEmployeeId(employeeId);
        else if (status != null) list = appealRepo.findByStatus(status);
        else list = appealRepo.findAll();
        return ApiResponse.ok(list);
    }

    @Transactional
    public ApiResponse<Appeal> createAppeal(Map<String, Object> body, Integer employeeId) {
        Appeal a = new Appeal();
        a.setResultId(((Number) body.get("resultId")).intValue());
        a.setEmployeeId(employeeId);
        a.setReason((String) body.get("reason"));
        a.setEvidence((String) body.get("evidence"));
        return ApiResponse.ok(appealRepo.save(a), "申诉已提交");
    }

    @Transactional
    public ApiResponse<Appeal> handleAppeal(Integer id, Integer handlerId, boolean accepted, String response) {
        Appeal a = appealRepo.findById(id).orElseThrow(() -> new RuntimeException("申诉不存在"));
        a.setStatus(accepted ? "ACCEPTED" : "REJECTED");
        a.setHandlerId(handlerId);
        a.setResponse(response);
        a.setResolvedAt(LocalDateTime.now());
        Appeal saved = appealRepo.save(a);
        // 通知申诉人
        Employee employee = empRepo.findById(saved.getEmployeeId()).orElse(null);
        if (employee != null && employee.getUserId() != null) {
            String title = accepted ? "申诉已受理" : "申诉被驳回";
            String content = "您的绩效申诉已被处理，结果：" + (accepted ? "受理" : "驳回") + "。处理意见：" + (response != null ? response : "无");
            sendNotification(employee.getUserId(), "APPEAL", title, content, saved.getId(), "APPEAL");
        }
        auditLogService.log(handlerId, null, "HANDLE_APPEAL", "APPEAL", saved.getId(),
                (accepted ? "受理" : "驳回") + "绩效申诉，resultId=" + saved.getResultId(), null);
        return ApiResponse.ok(saved, accepted ? "已受理" : "已驳回");
    }

    // ========== 消息通知 ==========
    public ApiResponse<List<Notification>> listNotifications(Integer userId) {
        return ApiResponse.ok(notificationRepo.findByUserIdOrderByCreatedAtDesc(userId));
    }

    public ApiResponse<Map<String, Object>> getUnreadCount(Integer userId) {
        long count = notificationRepo.countByUserIdAndIsReadFalse(userId);
        return ApiResponse.ok(Map.of("count", count));
    }

    @Transactional
    public ApiResponse<Void> markRead(Integer id) {
        Notification n = notificationRepo.findById(id).orElseThrow(() -> new RuntimeException("通知不存在"));
        n.setIsRead(true);
        notificationRepo.save(n);
        return ApiResponse.ok(null, "已标记为已读");
    }

    @Transactional
    public ApiResponse<Void> markAllRead(Integer userId) {
        List<Notification> list = notificationRepo.findByUserIdAndIsReadFalse(userId);
        for (Notification n : list) n.setIsRead(true);
        notificationRepo.saveAll(list);
        return ApiResponse.ok(null, "全部已读");
    }

    @Async
    public void broadcastCycleStatusNotification(Integer cycleId, String cycleName, String status) {
        String title = "考核周期状态变更";
        String content = "考核周期【" + cycleName + "】状态已更新为：" + status;
        List<Employee> employees = empRepo.findAll();
        for (Employee e : employees) {
            if (e.getUserId() != null) {
                sendNotification(e.getUserId(), "CYCLE_STATUS", title, content, cycleId, "PERFORMANCE_CYCLE");
            }
        }
    }

    @Transactional
    public void sendNotification(Integer userId, String type, String title, String content, Integer relatedId, String relatedType) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        n.setRelatedId(relatedId);
        n.setRelatedType(relatedType);
        notificationRepo.save(n);
    }
}
