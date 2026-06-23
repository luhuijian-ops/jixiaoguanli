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
    @Autowired private PerformanceInterviewRepository interviewRepo;
    @Autowired private ImprovementPlanRepository improvementPlanRepo;
    @Autowired private ImprovementPlanMilestoneRepository milestoneRepo;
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

    // ========== 绩效面谈 ==========

    public ApiResponse<List<PerformanceInterview>> listInterviews(Integer employeeId, Integer cycleId, Integer interviewerId) {
        List<PerformanceInterview> list;
        if (employeeId != null) list = interviewRepo.findByEmployeeId(employeeId);
        else if (cycleId != null) list = interviewRepo.findByCycleId(cycleId);
        else if (interviewerId != null) list = interviewRepo.findByInterviewerId(interviewerId);
        else list = interviewRepo.findAll();
        return ApiResponse.ok(list);
    }

    public ApiResponse<PerformanceInterview> getInterview(Integer id) {
        return ApiResponse.ok(interviewRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("面谈记录不存在")));
    }

    @Transactional
    public ApiResponse<PerformanceInterview> createInterview(Map<String, Object> body, Integer interviewerId) {
        Integer resultId = toInt(body.get("resultId"));
        if (resultId == null) throw new RuntimeException("resultId 不能为空");
        PerformanceResult result = resultRepo.findById(resultId)
                .orElseThrow(() -> new RuntimeException("考核结果不存在"));
        PerformanceInterview interview = new PerformanceInterview();
        interview.setResultId(resultId);
        interview.setEmployeeId(result.getEmployeeId());
        interview.setCycleId(result.getCycleId());
        interview.setInterviewerId(interviewerId);
        interview.setInterviewTime(parseDateTime(body.get("interviewTime")));
        interview.setLocation(truncate((String) body.get("location"), 200));
        interview.setContent(truncate((String) body.get("content"), 2000));
        interview.setImprovements(truncate((String) body.get("improvements"), 2000));
        interview.setStatus("PLANNED");
        PerformanceInterview saved = interviewRepo.save(interview);
        return ApiResponse.ok(saved, "创建成功");
    }

    @Transactional
    public ApiResponse<PerformanceInterview> updateInterview(Integer id, Map<String, Object> body) {
        PerformanceInterview interview = interviewRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("面谈记录不存在"));
        if (body.get("interviewTime") != null) interview.setInterviewTime(parseDateTime(body.get("interviewTime")));
        if (body.get("location") != null) interview.setLocation(truncate((String) body.get("location"), 200));
        if (body.get("content") != null) interview.setContent(truncate((String) body.get("content"), 2000));
        if (body.get("improvements") != null) interview.setImprovements(truncate((String) body.get("improvements"), 2000));
        if (body.get("status") != null) interview.setStatus((String) body.get("status"));
        return ApiResponse.ok(interviewRepo.save(interview), "更新成功");
    }

    @Transactional
    public ApiResponse<PerformanceInterview> signInterview(Integer id, Integer employeeId, String signature) {
        PerformanceInterview interview = interviewRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("面谈记录不存在"));
        if (employeeId == null || !interview.getEmployeeId().equals(employeeId)) {
            throw new RuntimeException("只能签署自己的面谈记录");
        }
        if (signature == null || signature.isBlank()) {
            throw new RuntimeException("签字内容不能为空");
        }
        interview.setEmployeeSignature(truncate(signature, 200));
        interview.setSignatureTime(LocalDateTime.now());
        interview.setStatus("SIGNED");
        return ApiResponse.ok(interviewRepo.save(interview), "签字确认成功");
    }

    // ========== PIP 改进计划 ==========

    public ApiResponse<List<ImprovementPlan>> listImprovementPlans(Integer employeeId, Integer managerId, String status) {
        List<ImprovementPlan> list;
        if (employeeId != null) list = improvementPlanRepo.findByEmployeeId(employeeId);
        else if (managerId != null) list = improvementPlanRepo.findByManagerId(managerId);
        else if (status != null) list = improvementPlanRepo.findByStatus(status);
        else list = improvementPlanRepo.findAll();
        return ApiResponse.ok(list);
    }

    public ApiResponse<ImprovementPlan> getImprovementPlan(Integer id) {
        return ApiResponse.ok(improvementPlanRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("改进计划不存在")));
    }

    @Transactional
    public ApiResponse<ImprovementPlan> createImprovementPlan(Map<String, Object> body, Integer managerId) {
        Integer resultId = toInt(body.get("resultId"));
        if (resultId == null) throw new RuntimeException("resultId 不能为空");
        PerformanceResult result = resultRepo.findById(resultId)
                .orElseThrow(() -> new RuntimeException("考核结果不存在"));
        LocalDateTime startDate = parseDateTime(body.get("startDate"));
        LocalDateTime endDate = parseDateTime(body.get("endDate"));
        if (startDate == null || endDate == null) throw new RuntimeException("开始日期和结束日期不能为空");
        if (!endDate.isAfter(startDate)) throw new RuntimeException("结束日期必须晚于开始日期");
        ImprovementPlan plan = new ImprovementPlan();
        plan.setResultId(resultId);
        plan.setEmployeeId(result.getEmployeeId());
        plan.setCycleId(result.getCycleId());
        plan.setManagerId(managerId);
        plan.setStartDate(startDate);
        plan.setEndDate(endDate);
        plan.setGoalDescription(truncate((String) body.get("goalDescription"), 2000));
        plan.setStatus("IN_PROGRESS");
        ImprovementPlan saved = improvementPlanRepo.save(plan);
        return ApiResponse.ok(saved, "创建成功");
    }

    @Transactional
    public ApiResponse<ImprovementPlan> updateImprovementPlan(Integer id, Map<String, Object> body) {
        ImprovementPlan plan = improvementPlanRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("改进计划不存在"));
        if (body.get("startDate") != null) plan.setStartDate(parseDateTime(body.get("startDate")));
        if (body.get("endDate") != null) plan.setEndDate(parseDateTime(body.get("endDate")));
        if (plan.getStartDate() != null && plan.getEndDate() != null && !plan.getEndDate().isAfter(plan.getStartDate())) {
            throw new RuntimeException("结束日期必须晚于开始日期");
        }
        if (body.get("goalDescription") != null) plan.setGoalDescription(truncate((String) body.get("goalDescription"), 2000));
        if (body.get("status") != null) plan.setStatus((String) body.get("status"));
        return ApiResponse.ok(improvementPlanRepo.save(plan), "更新成功");
    }

    @Transactional
    public ApiResponse<ImprovementPlanMilestone> addMilestone(Integer planId, Map<String, Object> body) {
        ImprovementPlan plan = improvementPlanRepo.findById(planId)
                .orElseThrow(() -> new RuntimeException("改进计划不存在"));
        String title = (String) body.get("title");
        if (title == null || title.isBlank()) throw new RuntimeException("里程碑标题不能为空");
        ImprovementPlanMilestone milestone = new ImprovementPlanMilestone();
        milestone.setPlanId(planId);
        milestone.setTitle(truncate(title, 200));
        milestone.setDescription(truncate((String) body.get("description"), 1000));
        milestone.setDueDate(parseDateTime(body.get("dueDate")));
        return ApiResponse.ok(milestoneRepo.save(milestone), "里程碑添加成功");
    }

    @Transactional
    public ApiResponse<ImprovementPlanMilestone> updateMilestone(Integer milestoneId, Map<String, Object> body) {
        ImprovementPlanMilestone milestone = milestoneRepo.findById(milestoneId)
                .orElseThrow(() -> new RuntimeException("里程碑不存在"));
        if (body.get("title") != null) {
            String title = (String) body.get("title");
            if (title.isBlank()) throw new RuntimeException("里程碑标题不能为空");
            milestone.setTitle(truncate(title, 200));
        }
        if (body.get("description") != null) milestone.setDescription(truncate((String) body.get("description"), 1000));
        if (body.get("dueDate") != null) milestone.setDueDate(parseDateTime(body.get("dueDate")));
        if (body.get("status") != null) {
            String status = (String) body.get("status");
            milestone.setStatus(status);
            if ("COMPLETED".equals(status)) {
                milestone.setCompletedAt(LocalDateTime.now());
            } else {
                milestone.setCompletedAt(null);
            }
        }
        if (body.get("comment") != null) milestone.setComment(truncate((String) body.get("comment"), 1000));
        return ApiResponse.ok(milestoneRepo.save(milestone), "更新成功");
    }

    private LocalDateTime parseDateTime(Object value) {
        if (value == null) return null;
        if (value instanceof LocalDateTime) return (LocalDateTime) value;
        try {
            String s = value.toString();
            if (s.length() == 10) s = s + "T00:00:00";
            return LocalDateTime.parse(s);
        } catch (Exception e) {
            throw new RuntimeException("日期格式无效: " + value);
        }
    }

    private Integer toInt(Object value) {
        if (value == null) return null;
        if (value instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
