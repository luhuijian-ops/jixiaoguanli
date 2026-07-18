package com.hr.performance.service;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.dto.DistributionCheckResult;
import com.hr.performance.dto.EvaluationProgressDto;
import com.hr.performance.dto.PerformanceArchiveDto;
import com.hr.performance.dto.PerformanceHistoryItem;
import com.hr.performance.dto.TalentGridItem;
import com.hr.performance.dto.TurnoverRiskItem;
import com.hr.performance.entity.*;
import com.hr.performance.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PerformanceService {

    @Autowired private PerformanceCycleRepository cycleRepo;
    @Autowired private PerformanceGoalRepository goalRepo;
    @Autowired private EvaluationRepository evalRepo;
    @Autowired private PerformanceResultRepository resultRepo;
    @Autowired private EmployeeRepository empRepo;
    @Autowired private EvaluationMatrixRepository matrixRepo;
    @Autowired private GradeDistributionRuleRepository ruleRepo;
    @Autowired private UserRepository userRepo;
    @Autowired private ExtensionService extensionService;
    @Autowired private AuditLogService auditLogService;
    @Autowired private ImprovementPlanRepository improvementPlanRepo;
    @Autowired private PermissionService permissionService;
    @Autowired private EvaluationWeightConfigRepository weightConfigRepo;
    @Autowired private com.hr.performance.service.workflow.WorkflowEngineService workflowEngineService;

    public ApiResponse<List<PerformanceCycle>> listCycles() {
        return ApiResponse.ok(cycleRepo.findAll());
    }

    public ApiResponse<PerformanceCycle> getCycle(Integer id) {
        return ApiResponse.ok(cycleRepo.findById(id).orElseThrow(() -> new RuntimeException("考核周期不存在")));
    }

    @Transactional
    public ApiResponse<PerformanceCycle> createCycle(Map<String, Object> body, Integer userId) {
        PerformanceCycle c = new PerformanceCycle();
        c.setName((String) body.get("name"));
        c.setStartDate(LocalDateTime.parse((String) body.get("startDate") + "T00:00:00"));
        c.setEndDate(LocalDateTime.parse((String) body.get("endDate") + "T00:00:00"));
        c.setReviewStart(LocalDateTime.parse((String) body.get("reviewStart") + "T00:00:00"));
        c.setReviewEnd(LocalDateTime.parse((String) body.get("reviewEnd") + "T00:00:00"));
        c.setDescription((String) body.get("description"));
        c.setCreatedBy(userId);
        PerformanceCycle saved = cycleRepo.save(c);
        auditLog("CREATE_CYCLE", "PERFORMANCE_CYCLE", saved.getId(), "创建考核周期：" + saved.getName());
        return ApiResponse.ok(saved, "创建成功");
    }

    @Transactional
    public ApiResponse<PerformanceCycle> updateCycle(Integer id, Map<String, Object> body) {
        PerformanceCycle c = cycleRepo.findById(id).orElseThrow(() -> new RuntimeException("考核周期不存在"));
        if (body.get("name") != null) c.setName((String) body.get("name"));
        if (body.get("description") != null) c.setDescription((String) body.get("description"));
        PerformanceCycle saved = cycleRepo.save(c);
        auditLog("UPDATE_CYCLE", "PERFORMANCE_CYCLE", saved.getId(), "更新考核周期基本信息");
        return ApiResponse.ok(saved, "更新成功");
    }

    @Transactional
    public ApiResponse<PerformanceCycle> updateStatus(Integer id, String status) {
        PerformanceCycle c = cycleRepo.findById(id).orElseThrow(() -> new RuntimeException("考核周期不存在"));
        String current = c.getStatus();
        boolean valid = switch (current) {
            case "DRAFT" -> "ACTIVE".equals(status);
            case "ACTIVE" -> "REVIEWING".equals(status);
            case "REVIEWING" -> "COMPLETED".equals(status);
            case "COMPLETED" -> "CLOSED".equals(status);
            default -> false;
        };
        if (!valid) {
            throw new RuntimeException("非法状态流转: " + current + " -> " + status);
        }

        // REVIEWING -> COMPLETED 需要走结果发布审批流程
        if ("REVIEWING".equals(current) && "COMPLETED".equals(status)) {
            Map<String, Object> context = new HashMap<>();
            context.put("cycleId", id);
            Integer creatorEmployeeId = empRepo.findByUserId(c.getCreatedBy())
                    .map(Employee::getId).orElse(null);
            if (creatorEmployeeId != null) {
                context.put("employeeId", creatorEmployeeId);
            }
            workflowEngineService.startInstance(
                    "RESULT_PUBLISH",
                    "cycle:" + id,
                    "考核周期【" + c.getName() + "】结果发布审批",
                    getCurrentUserId(),
                    context
            );
            auditLog("START_RESULT_PUBLISH_WORKFLOW", "PERFORMANCE_CYCLE", id,
                    "周期【" + c.getName() + "】提交结果发布审批");
            return ApiResponse.ok(c, "已提交结果发布审批，请等待审批完成");
        }

        c.setStatus(status);
        c = cycleRepo.save(c);
        if ("COMPLETED".equals(status)) {
            calculateResults(id);
        }
        String title = "考核周期状态变更";
        String content = "考核周期【" + c.getName() + "】状态已更新为：" + status;
        // 异步广播通知，避免大事务阻塞
        extensionService.broadcastCycleStatusNotification(id, c.getName(), status);
        auditLog("UPDATE_CYCLE_STATUS", "PERFORMANCE_CYCLE", c.getId(), "状态流转：" + current + " -> " + status);
        return ApiResponse.ok(c, "状态更新成功");
    }

    public ApiResponse<List<PerformanceGoal>> listGoals(Integer cycleId, Integer employeeId) {
        List<PerformanceGoal> list;
        if (cycleId != null && employeeId != null) list = goalRepo.findByCycleIdAndEmployeeId(cycleId, employeeId);
        else if (cycleId != null) list = goalRepo.findByCycleId(cycleId);
        else if (employeeId != null) list = goalRepo.findByEmployeeId(employeeId);
        else list = goalRepo.findAll();
        return ApiResponse.ok(list);
    }

    public PerformanceGoal getGoalById(Integer id) {
        return goalRepo.findById(id).orElse(null);
    }

    @Transactional
    public ApiResponse<PerformanceGoal> createGoal(Map<String, Object> body) {
        Integer cycleId = requireNumber(body.get("cycleId"), "cycleId").intValue();
        Integer employeeId = requireNumber(body.get("employeeId"), "employeeId").intValue();
        String title = requireString(body.get("title"), "title");
        Double weight = requireWeight(body.get("weight"));

        if (goalRepo.findByCycleIdAndEmployeeIdAndTitle(cycleId, employeeId, title).isPresent()) {
            throw new RuntimeException("该员工当前周期已存在同名指标：" + title);
        }

        PerformanceGoal g = new PerformanceGoal();
        g.setCycleId(cycleId);
        g.setEmployeeId(employeeId);
        g.setTitle(title);
        g.setDescription((String) body.get("description"));
        g.setWeight(weight);
        g.setTargetValue((String) body.get("targetValue"));
        g.setSource("CUSTOM");
        if (body.get("templateItemId") != null) g.setTemplateItemId(((Number) body.get("templateItemId")).intValue());
        PerformanceGoal saved = goalRepo.save(g);
        validateWeightSum(cycleId, employeeId);
        auditLog("CREATE_GOAL", "PERFORMANCE_GOAL", saved.getId(), "创建绩效目标：" + saved.getTitle());
        return ApiResponse.ok(saved, "创建成功");
    }

    @Transactional
    public ApiResponse<PerformanceGoal> updateGoal(Integer id, Map<String, Object> body) {
        PerformanceGoal g = goalRepo.findById(id).orElseThrow(() -> new RuntimeException("目标不存在"));
        // 不允许通过此处变更归属周期或员工
        if (body.get("cycleId") != null || body.get("employeeId") != null) {
            throw new RuntimeException("不允许修改目标所属周期或员工");
        }
        if (body.get("title") != null) g.setTitle((String) body.get("title"));
        if (body.get("description") != null) g.setDescription((String) body.get("description"));
        if (body.get("weight") != null) g.setWeight(requireWeight(body.get("weight")));
        if (body.get("targetValue") != null) g.setTargetValue((String) body.get("targetValue"));
        if (body.get("selfScore") != null) g.setSelfScore(((Number) body.get("selfScore")).doubleValue());
        if (body.get("managerScore") != null) g.setManagerScore(((Number) body.get("managerScore")).doubleValue());
        PerformanceGoal saved = goalRepo.save(g);
        validateWeightSum(g.getCycleId(), g.getEmployeeId());
        auditLog("UPDATE_GOAL", "PERFORMANCE_GOAL", saved.getId(), "更新绩效目标：" + saved.getTitle());
        return ApiResponse.ok(saved, "更新成功");
    }

    @Transactional
    public ApiResponse<Void> deleteGoal(Integer id) {
        PerformanceGoal g = goalRepo.findById(id).orElseThrow(() -> new RuntimeException("目标不存在"));
        goalRepo.delete(g);
        validateWeightSum(g.getCycleId(), g.getEmployeeId());
        auditLog("DELETE_GOAL", "PERFORMANCE_GOAL", id, "删除绩效目标：" + g.getTitle());
        return ApiResponse.ok(null, "删除成功");
    }

    @Transactional
    public ApiResponse<Void> replaceCustomGoals(Integer cycleId, Integer employeeId,
                                                 List<Map<String, Object>> items, Integer operatorId) {
        cycleRepo.findById(cycleId).orElseThrow(() -> new RuntimeException("考核周期不存在"));
        empRepo.findById(employeeId).orElseThrow(() -> new RuntimeException("员工不存在"));
        List<PerformanceGoal> existingCustom = goalRepo.findByCycleIdAndEmployeeIdAndSource(cycleId, employeeId, "CUSTOM");
        goalRepo.deleteAll(existingCustom);
        if (items != null) {
            for (Map<String, Object> item : items) {
                PerformanceGoal g = new PerformanceGoal();
                g.setCycleId(cycleId);
                g.setEmployeeId(employeeId);
                g.setTitle(requireString(item.get("title"), "指标标题"));
                g.setDescription((String) item.get("description"));
                g.setWeight(requireWeight(item.get("weight")));
                g.setTargetValue((String) item.get("targetValue"));
                g.setSource("CUSTOM");
                goalRepo.save(g);
            }
        }
        validateWeightSum(cycleId, employeeId);
        auditLog("REPLACE_CUSTOM_GOALS", "PERFORMANCE_GOAL", employeeId,
                "批量替换自定义指标，cycleId=" + cycleId + "，operatorId=" + operatorId);
        return ApiResponse.ok(null, "保存成功");
    }

    private void validateWeightSum(Integer cycleId, Integer employeeId) {
        List<PerformanceGoal> goals = goalRepo.findByCycleIdAndEmployeeId(cycleId, employeeId);
        if (goals.isEmpty()) {
            return;
        }
        double sum = goals.stream()
                .mapToDouble(g -> g.getWeight() != null ? g.getWeight() : 0)
                .sum();
        if (Math.abs(sum - 100.0) > 0.001) {
            throw new RuntimeException("该员工当前周期指标权重之和必须为 100，当前为 " + sum);
        }
    }

    private Number requireNumber(Object value, String fieldName) {
        if (value == null) {
            throw new RuntimeException(fieldName + " 不能为空");
        }
        if (!(value instanceof Number)) {
            throw new RuntimeException(fieldName + " 必须是数字");
        }
        return (Number) value;
    }

    private String requireString(Object value, String fieldName) {
        if (value == null || ((String) value).isBlank()) {
            throw new RuntimeException(fieldName + " 不能为空");
        }
        return (String) value;
    }

    private Double requireWeight(Object value) {
        if (value == null) {
            throw new RuntimeException("权重不能为空");
        }
        if (!(value instanceof Number)) {
            throw new RuntimeException("权重必须是数字");
        }
        double weight = ((Number) value).doubleValue();
        if (weight < 0 || weight > 100) {
            throw new RuntimeException("权重必须在 0-100 之间");
        }
        return weight;
    }

    public ApiResponse<List<Evaluation>> listEvaluations(Integer cycleId, Integer evaluateeId, Integer evaluatorId) {
        List<Evaluation> list;
        if (cycleId != null) list = evalRepo.findByCycleId(cycleId);
        else if (evaluateeId != null) list = evalRepo.findByEvaluateeId(evaluateeId);
        else if (evaluatorId != null) list = evalRepo.findByEvaluatorId(evaluatorId);
        else list = evalRepo.findAll();
        return ApiResponse.ok(list);
    }

    @Transactional
    public ApiResponse<Evaluation> createEvaluation(Map<String, Object> body, Integer evaluatorId) {
        Integer evaluateeId = ((Number) body.get("evaluateeId")).intValue();
        Integer cycleId = ((Number) body.get("cycleId")).intValue();
        String type = (String) body.get("type");
        if (evalRepo.findByEvaluateeIdAndEvaluatorIdAndCycleIdAndType(evaluateeId, evaluatorId, cycleId, type).isPresent()) {
            throw new RuntimeException("您已经对该员工进行过此类评价");
        }
        Evaluation e = new Evaluation();
        e.setEvaluateeId(evaluateeId);
        e.setEvaluatorId(evaluatorId);
        e.setCycleId(cycleId);
        e.setType(type);
        e.setScore(((Number) body.get("score")).doubleValue());
        e.setComment((String) body.get("comment"));
        e.setStrengths((String) body.get("strengths"));
        e.setImprovements((String) body.get("improvements"));
        Evaluation saved = evalRepo.save(e);
        Employee evaluatee = empRepo.findById(evaluateeId).orElse(null);
        if (evaluatee != null && evaluatee.getUserId() != null) {
            String typeLabel = switch (type) {
                case "SELF" -> "自评";
                case "SUPERIOR" -> "上级评价";
                case "PEER" -> "同事评价";
                case "SUBORDINATE" -> "下级评价";
                default -> type;
            };
            extensionService.sendNotification(evaluatee.getUserId(), "EVALUATION",
                    "收到新的绩效评价", "您收到一条新的" + typeLabel + "，请查看详情。",
                    saved.getId(), "EVALUATION");
        }
        auditLog("SUBMIT_EVALUATION", "EVALUATION", saved.getId(), "提交" + type + "，被评价人ID=" + evaluateeId);
        return ApiResponse.ok(saved, "评价提交成功");
    }

    public ApiResponse<List<PerformanceResult>> listResults(Integer cycleId, Integer employeeId) {
        List<PerformanceResult> list;
        if (cycleId != null) list = resultRepo.findByCycleId(cycleId);
        else if (employeeId != null) list = resultRepo.findByEmployeeId(employeeId);
        else list = resultRepo.findAll();
        return ApiResponse.ok(list);
    }

    public ApiResponse<List<Map<String, Object>>> getGoalTree(Integer cycleId) {
        List<PerformanceGoal> goals = cycleId != null ? goalRepo.findByCycleId(cycleId) : goalRepo.findAll();
        Map<Integer, Map<String, Object>> nodeMap = new HashMap<>();
        List<Map<String, Object>> roots = new ArrayList<>();
        for (PerformanceGoal g : goals) {
            Map<String, Object> node = new HashMap<>();
            node.put("id", g.getId());
            node.put("title", g.getTitle());
            node.put("employeeId", g.getEmployeeId());
            node.put("weight", g.getWeight());
            node.put("progress", g.getProgress());
            node.put("status", g.getStatus());
            node.put("parentGoalId", g.getParentGoalId());
            node.put("children", new ArrayList<Map<String, Object>>());
            nodeMap.put(g.getId(), node);
        }
        for (PerformanceGoal g : goals) {
            Map<String, Object> node = nodeMap.get(g.getId());
            if (g.getParentGoalId() != null && nodeMap.containsKey(g.getParentGoalId())) {
                Map<String, Object> parent = nodeMap.get(g.getParentGoalId());
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> children = (List<Map<String, Object>>) parent.get("children");
                children.add(node);
            } else {
                roots.add(node);
            }
        }
        return ApiResponse.ok(roots);
    }

    // ========== 评价进度监控 ==========

    public ApiResponse<List<EvaluationProgressDto>> getEvaluationProgress(Integer cycleId, Integer departmentId) {
        if (cycleId == null) {
            throw new RuntimeException("cycleId 不能为空");
        }
        PerformanceCycle cycle = cycleRepo.findById(cycleId).orElseThrow(() -> new RuntimeException("考核周期不存在"));
        List<EvaluationMatrix> matrices = matrixRepo.findByCycleId(cycleId);
        Map<Integer, Set<String>> requiredMap = new HashMap<>();
        for (EvaluationMatrix m : matrices) {
            requiredMap.computeIfAbsent(m.getEvaluateeId(), k -> new HashSet<>()).add(m.getType());
        }
        if (requiredMap.isEmpty()) {
            List<Employee> employees = empRepo.findAll();
            for (Employee e : employees) {
                requiredMap.computeIfAbsent(e.getId(), k -> new HashSet<>()).addAll(Set.of("SELF", "SUPERIOR"));
            }
        }

        List<EvaluationProgressDto> result = new ArrayList<>();
        for (Integer employeeId : requiredMap.keySet()) {
            Employee emp = empRepo.findById(employeeId).orElse(null);
            if (emp == null) continue;
            if (departmentId != null && !departmentId.equals(emp.getDepartmentId())) continue;

            Set<String> requiredTypes = requiredMap.get(employeeId);
            Map<String, Boolean> completedByType = new LinkedHashMap<>();
            int completed = 0;
            for (String type : List.of("SELF", "SUPERIOR", "PEER", "SUBORDINATE")) {
                boolean required = requiredTypes.contains(type);
                boolean done = required && evalRepo.countByCycleIdAndEvaluateeIdAndType(cycleId, employeeId, type) > 0;
                completedByType.put(type, !required || done);
                if (!required || done) completed++;
            }
            int total = 4;
            double rate = Math.round((completed * 100.0 / total) * 100.0) / 100.0;

            EvaluationProgressDto dto = new EvaluationProgressDto();
            dto.setEmployeeId(employeeId);
            dto.setEmployeeName(emp.getUser() != null ? emp.getUser().getName() : "");
            dto.setDepartmentName(emp.getDepartment() != null ? emp.getDepartment().getName() : "");
            dto.setCycleId(cycleId);
            dto.setCycleName(cycle.getName());
            dto.setCompletedByType(completedByType);
            dto.setCompletionRate(rate);
            dto.setOverallCompleted(completed == total);
            result.add(dto);
        }
        return ApiResponse.ok(result);
    }

    @Transactional
    public ApiResponse<Void> remindEvaluator(Integer evaluateeId, Integer cycleId, String type) {
        List<EvaluationMatrix> matrices = matrixRepo.findByCycleId(cycleId).stream()
                .filter(m -> m.getEvaluateeId().equals(evaluateeId) && m.getType().equals(type))
                .toList();
        if (matrices.isEmpty()) {
            throw new RuntimeException("未找到对应的评价关系");
        }
        if (!permissionService.canViewEmployee(getCurrentUserId(), getCurrentRole(), evaluateeId)) {
            throw new RuntimeException("无权催办该员工的评价");
        }
        Employee evaluatee = empRepo.findById(evaluateeId).orElse(null);
        String evaluateeName = evaluatee != null && evaluatee.getUser() != null ? evaluatee.getUser().getName() : "";
        for (EvaluationMatrix m : matrices) {
            Employee evaluator = empRepo.findById(m.getEvaluatorId()).orElse(null);
            if (evaluator != null && evaluator.getUserId() != null) {
                extensionService.sendNotification(evaluator.getUserId(), "EVALUATION_REMIND",
                        "评价催办提醒",
                        "请您尽快完成对 " + evaluateeName + " 的" + type + "评价。",
                        m.getId(), "EVALUATION_MATRIX");
            }
        }
        auditLog("REMIND_EVALUATION", "EVALUATION_MATRIX", evaluateeId, "催办 " + type + " 评价，cycleId=" + cycleId);
        return ApiResponse.ok(null, "催办已发送");
    }

    // ========== 强制分布规则 ==========

    public ApiResponse<List<GradeDistributionRule>> getDistributionRules(Integer cycleId) {
        List<GradeDistributionRule> rules = cycleId != null ? ruleRepo.findByCycleId(cycleId) : ruleRepo.findByCycleIdIsNull();
        if (rules.isEmpty() && cycleId != null) {
            rules = ruleRepo.findByCycleIdIsNull();
        }
        return ApiResponse.ok(rules);
    }

    @Transactional
    public ApiResponse<List<GradeDistributionRule>> saveDistributionRules(Integer cycleId, List<Map<String, Object>> rules) {
        if (cycleId != null) {
            ruleRepo.findByCycleId(cycleId).forEach(ruleRepo::delete);
        } else {
            ruleRepo.findByCycleIdIsNull().forEach(ruleRepo::delete);
        }
        List<GradeDistributionRule> saved = new ArrayList<>();
        for (Map<String, Object> r : rules) {
            GradeDistributionRule rule = new GradeDistributionRule();
            rule.setCycleId(cycleId);
            rule.setGrade((String) r.get("grade"));
            rule.setMaxPercent(r.get("maxPercent") != null ? ((Number) r.get("maxPercent")).doubleValue() : null);
            rule.setMinPercent(r.get("minPercent") != null ? ((Number) r.get("minPercent")).doubleValue() : null);
            saved.add(ruleRepo.save(rule));
        }
        auditLog("SAVE_DISTRIBUTION_RULES", "GRADE_DISTRIBUTION_RULE", cycleId != null ? cycleId : 0,
                "保存" + (cycleId != null ? "周期" + cycleId : "全局") + "强制分布规则");
        return ApiResponse.ok(saved, "保存成功");
    }

    public ApiResponse<List<DistributionCheckResult>> checkDistribution(Integer cycleId) {
        List<PerformanceResult> results = cycleId != null ? resultRepo.findByCycleId(cycleId) : resultRepo.findAll();
        return ApiResponse.ok(validateDistribution(cycleId, results, false));
    }

    private List<DistributionCheckResult> validateDistribution(Integer cycleId, List<PerformanceResult> results, boolean writeBack) {
        List<GradeDistributionRule> rules = getDistributionRules(cycleId).getData();
        if (rules.isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, GradeDistributionRule> ruleMap = rules.stream()
                .collect(Collectors.toMap(GradeDistributionRule::getGrade, r -> r));
        int total = results.size();
        Map<String, Long> countMap = results.stream()
                .collect(Collectors.groupingBy(PerformanceResult::getGrade, Collectors.counting()));

        List<DistributionCheckResult> checkResults = new ArrayList<>();
        for (String grade : List.of("A", "B", "C", "D", "E")) {
            GradeDistributionRule rule = ruleMap.get(grade);
            if (rule == null) continue;
            long actualCount = countMap.getOrDefault(grade, 0L);
            double actualPercent = total > 0 ? Math.round(actualCount * 10000.0 / total) / 100.0 : 0;
            boolean violation = false;
            StringBuilder msg = new StringBuilder();
            if (rule.getMaxPercent() != null && actualPercent > rule.getMaxPercent()) {
                violation = true;
                msg.append("超出上限 ").append(rule.getMaxPercent()).append("%; ");
            }
            if (rule.getMinPercent() != null && actualPercent < rule.getMinPercent()) {
                violation = true;
                msg.append("低于下限 ").append(rule.getMinPercent()).append("%; ");
            }
            DistributionCheckResult dcr = new DistributionCheckResult();
            dcr.setGrade(grade);
            dcr.setActualCount((int) actualCount);
            dcr.setActualPercent(actualPercent);
            dcr.setExpectedMax(rule.getMaxPercent());
            dcr.setExpectedMin(rule.getMinPercent());
            dcr.setViolation(violation);
            dcr.setMessage(violation ? msg.toString().trim() : "符合规则");
            checkResults.add(dcr);

            if (writeBack) {
                String violationText = violation ? grade + ":" + msg.toString().trim() : null;
                for (PerformanceResult r : results) {
                    if (grade.equals(r.getGrade())) {
                        r.setDistributionViolation(violationText);
                    }
                }
            }
        }
        return checkResults;
    }

    // ========== 结果计算 ==========

    public void calculateResults(Integer cycleId) {
        EvaluationWeightConfig weights = loadWeightConfig(cycleId);

        List<PerformanceGoal> goals = goalRepo.findByCycleId(cycleId);
        Map<Integer, List<Double>> selfScores = new HashMap<>();
        Map<Integer, List<Double>> mgrScores = new HashMap<>();
        for (PerformanceGoal g : goals) {
            selfScores.computeIfAbsent(g.getEmployeeId(), k -> new ArrayList<>())
                    .add(g.getSelfScore() != null ? g.getSelfScore() * g.getWeight() / 100 : 0);
            mgrScores.computeIfAbsent(g.getEmployeeId(), k -> new ArrayList<>())
                    .add(g.getManagerScore() != null ? g.getManagerScore() * g.getWeight() / 100 : 0);
        }

        List<Evaluation> evaluations = evalRepo.findByCycleId(cycleId);
        Map<Integer, Map<String, List<Double>>> evalMap = new HashMap<>();
        for (Evaluation e : evaluations) {
            evalMap.computeIfAbsent(e.getEvaluateeId(), k -> new HashMap<>())
                    .computeIfAbsent(e.getType(), k -> new ArrayList<>()).add(e.getScore());
        }

        List<PerformanceResult> results = new ArrayList<>();
        for (Integer empId : selfScores.keySet()) {
            double selfScore = avg(selfScores.get(empId));
            double supScore = avg(mgrScores.get(empId));
            Map<String, List<Double>> ev = evalMap.getOrDefault(empId, Collections.emptyMap());
            double selfEval = avg(ev.getOrDefault("SELF", Collections.emptyList()));
            double supEval = avg(ev.getOrDefault("SUPERIOR", Collections.emptyList()));
            double peerEval = avg(ev.getOrDefault("PEER", Collections.emptyList()));
            double subEval = avg(ev.getOrDefault("SUBORDINATE", Collections.emptyList()));

            double total = 0, count = 0;
            if (selfScore > 0) { total += selfScore * weights.getSelfGoalWeight(); count++; }
            if (supScore > 0) { total += supScore * weights.getSuperiorGoalWeight(); count++; }
            if (selfEval > 0) { total += selfEval * weights.getSelfEvalWeight(); count++; }
            if (supEval > 0) { total += supEval * weights.getSuperiorEvalWeight(); count++; }
            if (peerEval > 0) { total += peerEval * weights.getPeerEvalWeight(); count++; }
            if (subEval > 0) { total += subEval * weights.getSubordinateEvalWeight(); count++; }

            double totalScore = count > 0 ? Math.round(total * 100.0) / 100.0 : 0;
            String grade = totalScore >= 90 ? "A" : totalScore >= 80 ? "B" : totalScore >= 70 ? "C" : totalScore >= 60 ? "D" : "E";

            PerformanceResult r = resultRepo.findByEmployeeIdAndCycleId(empId, cycleId).orElse(new PerformanceResult());
            r.setEmployeeId(empId);
            r.setCycleId(cycleId);
            r.setTotalScore(totalScore);
            r.setSelfScore(selfScore > 0 ? selfScore : null);
            r.setSuperiorScore(supScore > 0 ? supScore : null);
            r.setPeerScore(peerEval > 0 ? peerEval : null);
            r.setGrade(grade);
            r.setFeedback(generateFeedback(grade));
            r.setStatus("PUBLISHED");
            r.setDistributionViolation(null);
            results.add(resultRepo.save(r));
        }

        results.sort((a, b) -> Double.compare(b.getTotalScore(), a.getTotalScore()));
        for (int i = 0; i < results.size(); i++) {
            PerformanceResult r = results.get(i);
            r.setRanking(i + 1);
            resultRepo.save(r);
        }

        validateDistribution(cycleId, results, true);
        resultRepo.saveAll(results);
    }

    private EvaluationWeightConfig loadWeightConfig(Integer cycleId) {
        return weightConfigRepo.findByCycleId(cycleId)
                .orElseGet(() -> weightConfigRepo.findByCycleIdIsNull().orElseGet(() -> {
                    EvaluationWeightConfig def = new EvaluationWeightConfig();
                    def.setSelfGoalWeight(0.2);
                    def.setSuperiorGoalWeight(0.3);
                    def.setSelfEvalWeight(0.1);
                    def.setSuperiorEvalWeight(0.2);
                    def.setPeerEvalWeight(0.1);
                    def.setSubordinateEvalWeight(0.1);
                    return def;
                }));
    }

    private String generateFeedback(String grade) {
        switch (grade) {
            case "A": return "表现卓越，远超预期。请在后续工作中继续发挥标杆引领作用，带动团队共同成长。";
            case "B": return "表现良好，全面达到预期目标。建议在优势领域持续深耕，同时关注待改进点。";
            case "C": return "表现合格，基本达到岗位要求。建议与主管沟通，制定针对性的能力提升计划。";
            case "D": return "表现待改进，部分目标未达成。请主动与主管进行深入面谈，明确改进方向并制定行动计划。";
            case "E": return "表现不合格，与岗位要求存在较大差距。必须立即制定绩效改进计划（PIP），并在规定期限内完成整改。";
            default: return "";
        }
    }

    private double avg(List<Double> list) {
        if (list == null || list.isEmpty()) return 0;
        return list.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    private void auditLog(String action, String entityType, Integer entityId, String details) {
        Integer userId = getCurrentUserId();
        if (userId == null) return;
        User user = userRepo.findById(userId).orElse(null);
        auditLogService.log(userId, user != null ? user.getName() : null, action, entityType, entityId, details, null);
    }

    // ========== 绩效档案与趋势 ==========

    public ApiResponse<PerformanceArchiveDto> getPerformanceArchive(Integer employeeId) {
        Employee emp = empRepo.findById(employeeId)
                .orElseThrow(() -> new RuntimeException("员工不存在"));
        List<PerformanceResult> results = resultRepo.findByEmployeeId(employeeId);
        results.sort(Comparator.comparing(r -> r.getCycle() != null ? r.getCycle().getStartDate() : r.getCreatedAt()));

        PerformanceArchiveDto dto = new PerformanceArchiveDto();
        dto.setEmployeeId(employeeId);
        dto.setEmployeeName(emp.getUser() != null ? emp.getUser().getName() : "");
        dto.setDepartmentName(emp.getDepartment() != null ? emp.getDepartment().getName() : "");
        dto.setPosition(emp.getPosition());
        dto.setLevel(emp.getLevel());

        List<PerformanceHistoryItem> history = new ArrayList<>();
        for (PerformanceResult r : results) {
            PerformanceHistoryItem item = new PerformanceHistoryItem();
            item.setCycleId(r.getCycleId());
            item.setCycleName(r.getCycle() != null ? r.getCycle().getName() : "");
            item.setTotalScore(r.getTotalScore());
            item.setGrade(r.getGrade());
            item.setRanking(r.getRanking());
            item.setCreatedAt(r.getCreatedAt());
            history.add(item);
        }
        dto.setHistory(history);
        return ApiResponse.ok(dto);
    }

    public ApiResponse<List<Map<String, Object>>> getPerformanceTrend(Integer employeeId) {
        Employee emp = empRepo.findById(employeeId)
                .orElseThrow(() -> new RuntimeException("员工不存在"));
        List<PerformanceResult> results = resultRepo.findByEmployeeId(employeeId);
        results.sort(Comparator.comparing(r -> r.getCycle() != null ? r.getCycle().getStartDate() : r.getCreatedAt()));

        List<Map<String, Object>> trend = new ArrayList<>();
        for (PerformanceResult r : results) {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("cycleId", r.getCycleId());
            point.put("cycleName", r.getCycle() != null ? r.getCycle().getName() : "");
            point.put("totalScore", r.getTotalScore());
            point.put("grade", r.getGrade());
            point.put("ranking", r.getRanking());
            trend.add(point);
        }
        return ApiResponse.ok(trend);
    }

    // ========== 人才九宫格 ==========

    public ApiResponse<List<TalentGridItem>> getTalentGrid(Integer departmentId, Integer userId, String role) {
        Set<Integer> accessibleIds = permissionService.getAccessibleEmployeeIds(userId, role);
        List<Employee> employees;
        if (permissionService.getDataScope(role, userId) == PermissionService.DataScope.ALL) {
            employees = empRepo.findAll();
        } else {
            employees = empRepo.findAllById(accessibleIds);
        }
        List<TalentGridItem> items = new ArrayList<>();
        for (Employee emp : employees) {
            if (departmentId != null && !departmentId.equals(emp.getDepartmentId())) continue;
            List<PerformanceResult> results = resultRepo.findByEmployeeId(emp.getId());
            if (results.isEmpty()) continue;
            PerformanceResult latest = results.stream()
                    .max(Comparator.comparing(r -> r.getCycle() != null ? r.getCycle().getStartDate() : r.getCreatedAt()))
                    .orElse(null);
            if (latest == null) continue;
            Double potentialScore = emp.getPotentialScore() != null ? emp.getPotentialScore() : 50.0;
            String performanceLevel = classifyPerformanceLevel(latest.getTotalScore());
            String potentialLevel = classifyPotentialLevel(potentialScore);
            TalentGridItem item = new TalentGridItem();
            item.setEmployeeId(emp.getId());
            item.setEmployeeName(emp.getUser() != null ? emp.getUser().getName() : "");
            item.setDepartmentName(emp.getDepartment() != null ? emp.getDepartment().getName() : "");
            item.setPosition(emp.getPosition());
            item.setPerformanceScore(latest.getTotalScore());
            item.setPotentialScore(potentialScore);
            item.setPerformanceLevel(performanceLevel);
            item.setPotentialLevel(potentialLevel);
            item.setGridLabel(resolveGridLabel(performanceLevel, potentialLevel));
            items.add(item);
        }
        return ApiResponse.ok(items);
    }

    private String classifyPerformanceLevel(Double score) {
        if (score == null) return "LOW";
        if (score >= 80) return "HIGH";
        if (score >= 60) return "MEDIUM";
        return "LOW";
    }

    private String classifyPotentialLevel(Double score) {
        if (score == null) return "MEDIUM";
        if (score >= 80) return "HIGH";
        if (score >= 60) return "MEDIUM";
        return "LOW";
    }

    private String resolveGridLabel(String performanceLevel, String potentialLevel) {
        return switch (performanceLevel + "_" + potentialLevel) {
            case "HIGH_HIGH" -> "明星员工";
            case "HIGH_MEDIUM" -> "核心骨干";
            case "HIGH_LOW" -> "老黄牛";
            case "MEDIUM_HIGH" -> "潜力股";
            case "MEDIUM_MEDIUM" -> "稳定贡献";
            case "MEDIUM_LOW" -> "待观察";
            case "LOW_HIGH" -> "新生力量";
            case "LOW_MEDIUM" -> "需提升";
            case "LOW_LOW" -> "问题员工";
            default -> "待观察";
        };
    }

    // ========== 离职风险预警 ==========

    public ApiResponse<List<TurnoverRiskItem>> getTurnoverRisks(Integer departmentId, Integer userId, String role) {
        Set<Integer> accessibleIds = permissionService.getAccessibleEmployeeIds(userId, role);
        List<Employee> employees;
        if (permissionService.getDataScope(role, userId) == PermissionService.DataScope.ALL) {
            employees = empRepo.findAll();
        } else {
            employees = empRepo.findAllById(accessibleIds);
        }
        List<TurnoverRiskItem> risks = new ArrayList<>();
        for (Employee emp : employees) {
            if (departmentId != null && !departmentId.equals(emp.getDepartmentId())) continue;
            List<PerformanceResult> results = resultRepo.findByEmployeeId(emp.getId());
            if (results.isEmpty()) continue;
            List<PerformanceResult> sorted = new ArrayList<>(results);
            sorted.sort(Comparator.comparing((PerformanceResult r) ->
                    r.getCycle() != null ? r.getCycle().getStartDate() : r.getCreatedAt()).reversed());
            PerformanceResult latest = sorted.get(0);
            PerformanceResult previous = sorted.size() > 1 ? sorted.get(1) : null;

            String riskLevel;
            String riskReason;
            if (isLowGrade(latest.getGrade()) && (previous != null && isLowGrade(previous.getGrade()))) {
                riskLevel = "HIGH";
                riskReason = "连续两个周期低绩效（" + previous.getGrade() + "、" + latest.getGrade() + "）";
            } else if (isLowGrade(latest.getGrade())) {
                riskLevel = "MEDIUM";
                riskReason = "最近周期低绩效（" + latest.getGrade() + "）";
            } else if ("C".equals(latest.getGrade()) && (previous != null && isLowGrade(previous.getGrade()))) {
                riskLevel = "MEDIUM";
                riskReason = "上周期低绩效，本周期仍为 C";
            } else if ("C".equals(latest.getGrade())) {
                riskLevel = "LOW";
                riskReason = "最近周期绩效为 C，需关注";
            } else {
                continue;
            }

            List<ImprovementPlan> plans = improvementPlanRepo.findByEmployeeId(emp.getId());
            String pipStatus = plans.stream()
                    .max(Comparator.comparing(ImprovementPlan::getCreatedAt))
                    .map(ImprovementPlan::getStatus)
                    .orElse("NONE");
            if (("IN_PROGRESS".equals(pipStatus) || "AT_RISK".equals(pipStatus)) && "MEDIUM".equals(riskLevel)) {
                riskLevel = "HIGH";
                riskReason = riskReason + "，且 PIP 计划推进不顺利";
            }

            TurnoverRiskItem item = new TurnoverRiskItem();
            item.setEmployeeId(emp.getId());
            item.setEmployeeName(emp.getUser() != null ? emp.getUser().getName() : "");
            item.setDepartmentName(emp.getDepartment() != null ? emp.getDepartment().getName() : "");
            item.setPosition(emp.getPosition());
            item.setRiskLevel(riskLevel);
            item.setRiskReason(riskReason);
            item.setLatestGrade(latest.getGrade());
            item.setLatestScore(latest.getTotalScore());
            item.setPipStatus(pipStatus);
            item.setLastResultAt(latest.getCreatedAt());
            risks.add(item);
        }
        return ApiResponse.ok(risks);
    }

    private boolean isLowGrade(String grade) {
        return "D".equals(grade) || "E".equals(grade);
    }

    // ========== 个人趋势分析 ==========

    public ApiResponse<Map<String, Object>> getPersonalTrendAnalysis(Integer employeeId) {
        Employee emp = empRepo.findById(employeeId)
                .orElseThrow(() -> new RuntimeException("员工不存在"));
        List<PerformanceResult> sorted = new ArrayList<>(resultRepo.findByEmployeeId(employeeId));
        sorted.sort(Comparator.comparing((PerformanceResult r) ->
                r.getCycle() != null ? r.getCycle().getStartDate() : r.getCreatedAt()));

        List<Map<String, Object>> points = new ArrayList<>();
        double total = 0;
        String previousGrade = null;
        for (PerformanceResult r : sorted) {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("cycleId", r.getCycleId());
            point.put("cycleName", r.getCycle() != null ? r.getCycle().getName() : "");
            point.put("totalScore", r.getTotalScore());
            point.put("selfScore", r.getSelfScore());
            point.put("superiorScore", r.getSuperiorScore());
            point.put("peerScore", r.getPeerScore());
            point.put("grade", r.getGrade());
            point.put("ranking", r.getRanking());
            String trend = previousGrade == null ? "INITIAL" : gradeTrend(previousGrade, r.getGrade());
            point.put("trend", trend);
            points.add(point);
            total += r.getTotalScore() != null ? r.getTotalScore() : 0;
            previousGrade = r.getGrade();
        }
        Map<String, Object> analysis = new LinkedHashMap<>();
        analysis.put("employeeId", employeeId);
        analysis.put("employeeName", emp.getUser() != null ? emp.getUser().getName() : "");
        analysis.put("departmentName", emp.getDepartment() != null ? emp.getDepartment().getName() : "");
        analysis.put("averageScore", sorted.isEmpty() ? 0 : Math.round((total / sorted.size()) * 100.0) / 100.0);
        analysis.put("totalCycles", sorted.size());
        analysis.put("latestGrade", sorted.isEmpty() ? null : sorted.get(sorted.size() - 1).getGrade());
        analysis.put("points", points);
        return ApiResponse.ok(analysis);
    }

    private String gradeTrend(String previous, String current) {
        Map<String, Integer> order = Map.of("A", 5, "B", 4, "C", 3, "D", 2, "E", 1);
        Integer prev = order.getOrDefault(previous, 0);
        Integer cur = order.getOrDefault(current, 0);
        if (cur > prev) return "UP";
        if (cur < prev) return "DOWN";
        return "FLAT";
    }

    private Integer getCurrentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof Number n) {
            return n.intValue();
        }
        return null;
    }

    private String getCurrentRole() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return auth.getAuthorities().stream()
                .filter(a -> a.getAuthority().startsWith("ROLE_"))
                .map(a -> a.getAuthority().substring(5))
                .findFirst()
                .orElse(null);
    }
}
