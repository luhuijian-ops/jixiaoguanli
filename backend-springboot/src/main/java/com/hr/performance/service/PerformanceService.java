package com.hr.performance.service;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.entity.*;
import com.hr.performance.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class PerformanceService {

    @Autowired private PerformanceCycleRepository cycleRepo;
    @Autowired private PerformanceGoalRepository goalRepo;
    @Autowired private EvaluationRepository evalRepo;
    @Autowired private PerformanceResultRepository resultRepo;
    @Autowired private EmployeeRepository empRepo;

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
        return ApiResponse.ok(cycleRepo.save(c), "创建成功");
    }

    @Transactional
    public ApiResponse<PerformanceCycle> updateCycle(Integer id, Map<String, Object> body) {
        PerformanceCycle c = cycleRepo.findById(id).orElseThrow(() -> new RuntimeException("考核周期不存在"));
        if (body.get("name") != null) c.setName((String) body.get("name"));
        if (body.get("description") != null) c.setDescription((String) body.get("description"));
        return ApiResponse.ok(cycleRepo.save(c), "更新成功");
    }

    @Transactional
    public ApiResponse<PerformanceCycle> updateStatus(Integer id, String status) {
        PerformanceCycle c = cycleRepo.findById(id).orElseThrow(() -> new RuntimeException("考核周期不存在"));
        c.setStatus(status);
        c = cycleRepo.save(c);
        if ("COMPLETED".equals(status)) calculateResults(id);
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

    @Transactional
    public ApiResponse<PerformanceGoal> createGoal(Map<String, Object> body) {
        PerformanceGoal g = new PerformanceGoal();
        g.setCycleId(((Number) body.get("cycleId")).intValue());
        g.setEmployeeId(((Number) body.get("employeeId")).intValue());
        g.setTitle((String) body.get("title"));
        g.setDescription((String) body.get("description"));
        g.setWeight(((Number) body.get("weight")).doubleValue());
        g.setTargetValue((String) body.get("targetValue"));
        return ApiResponse.ok(goalRepo.save(g), "创建成功");
    }

    @Transactional
    public ApiResponse<PerformanceGoal> updateGoal(Integer id, Map<String, Object> body) {
        PerformanceGoal g = goalRepo.findById(id).orElseThrow(() -> new RuntimeException("目标不存在"));
        if (body.get("title") != null) g.setTitle((String) body.get("title"));
        if (body.get("description") != null) g.setDescription((String) body.get("description"));
        if (body.get("weight") != null) g.setWeight(((Number) body.get("weight")).doubleValue());
        if (body.get("selfScore") != null) g.setSelfScore(((Number) body.get("selfScore")).doubleValue());
        if (body.get("managerScore") != null) g.setManagerScore(((Number) body.get("managerScore")).doubleValue());
        return ApiResponse.ok(goalRepo.save(g), "更新成功");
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
        return ApiResponse.ok(evalRepo.save(e), "评价提交成功");
    }

    public ApiResponse<List<PerformanceResult>> listResults(Integer cycleId, Integer employeeId) {
        List<PerformanceResult> list;
        if (cycleId != null) list = resultRepo.findByCycleId(cycleId);
        else if (employeeId != null) list = resultRepo.findByEmployeeId(employeeId);
        else list = resultRepo.findAll();
        return ApiResponse.ok(list);
    }

    private void calculateResults(Integer cycleId) {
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

        for (Integer empId : selfScores.keySet()) {
            double selfScore = avg(selfScores.get(empId));
            double supScore = avg(mgrScores.get(empId));
            Map<String, List<Double>> ev = evalMap.getOrDefault(empId, Collections.emptyMap());
            double selfEval = avg(ev.getOrDefault("SELF", Collections.emptyList()));
            double supEval = avg(ev.getOrDefault("SUPERIOR", Collections.emptyList()));
            double peerEval = avg(ev.getOrDefault("PEER", Collections.emptyList()));
            double subEval = avg(ev.getOrDefault("SUBORDINATE", Collections.emptyList()));

            double total = 0, count = 0;
            if (selfScore > 0) { total += selfScore * 0.2; count++; }
            if (supScore > 0) { total += supScore * 0.3; count++; }
            if (selfEval > 0) { total += selfEval * 0.1; count++; }
            if (supEval > 0) { total += supEval * 0.2; count++; }
            if (peerEval > 0) { total += peerEval * 0.1; count++; }
            if (subEval > 0) { total += subEval * 0.1; count++; }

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
            resultRepo.save(r);
        }
    }

    private double avg(List<Double> list) {
        if (list == null || list.isEmpty()) return 0;
        return list.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }
}
