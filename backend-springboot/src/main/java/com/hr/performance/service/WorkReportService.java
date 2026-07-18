package com.hr.performance.service;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.dto.WorkReportRequest;
import com.hr.performance.entity.Employee;
import com.hr.performance.entity.WorkReport;
import com.hr.performance.repository.EmployeeRepository;
import com.hr.performance.repository.WorkReportRepository;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * 工作汇报服务（日报 / 周报）
 *
 * 状态机：DRAFT -> SUBMITTED -> CONFIRMED / REJECTED
 */
@Service
@Hidden
public class WorkReportService {

    @Autowired private WorkReportRepository reportRepo;
    @Autowired private EmployeeRepository empRepo;

    /**
     * 列表查询：根据 role 与 employeeId 自动收敛可见范围
     */
    public ApiResponse<List<WorkReport>> list(Integer employeeId, String type, Integer goalId, Integer cycleId,
                                              String status,
                                              Integer currentUserId, String role) {
        List<WorkReport> list;
        if ("EMPLOYEE".equals(role)) {
            Integer empId = empRepo.findByUserId(currentUserId).map(Employee::getId).orElse(null);
            if (empId == null) return ApiResponse.ok(Collections.emptyList());
            if (goalId != null) {
                list = reportRepo.findByGoalIdOrderByReportDateDesc(goalId);
                list.removeIf(r -> !empId.equals(r.getEmployeeId()));
            } else if (cycleId != null) {
                list = reportRepo.findByCycleIdOrderByReportDateDesc(cycleId);
                list.removeIf(r -> !empId.equals(r.getEmployeeId()));
            } else {
                list = reportRepo.findByEmployeeIdOrderByReportDateDesc(empId);
            }
            if (type != null) list.removeIf(r -> !type.equals(r.getType()));
            if (status != null) list.removeIf(r -> !status.equals(r.getStatus()));
            return ApiResponse.ok(list);
        }
        // ADMIN / HR / MANAGER：可按需过滤
        if (goalId != null) {
            list = reportRepo.findByGoalIdOrderByReportDateDesc(goalId);
        } else if (cycleId != null) {
            list = reportRepo.findByCycleIdOrderByReportDateDesc(cycleId);
        } else if (employeeId != null) {
            list = type == null
                    ? reportRepo.findByEmployeeIdOrderByReportDateDesc(employeeId)
                    : reportRepo.findByEmployeeIdAndTypeOrderByReportDateDesc(employeeId, type);
        } else {
            list = reportRepo.findAll();
        }
        if (type != null && employeeId == null) {
            list.removeIf(r -> !type.equals(r.getType()));
        }
        if (status != null) {
            list.removeIf(r -> !status.equals(r.getStatus()));
        }
        return ApiResponse.ok(list);
    }

    public ApiResponse<WorkReport> getById(Integer id) {
        return reportRepo.findById(id)
                .map(ApiResponse::ok)
                .orElse(ApiResponse.fail("工作汇报不存在"));
    }

    @Transactional
    public ApiResponse<WorkReport> createOrUpdate(WorkReportRequest req, Integer currentUserId, String role) {
        validateRequest(req);
        WorkReport w;
        if (req.getId() != null) {
            w = reportRepo.findById(req.getId()).orElseThrow(() -> new RuntimeException("工作汇报不存在"));
            ensureEditable(w, currentUserId, role);
        } else {
            w = new WorkReport();
            // 员工只能为自己创建
            if ("EMPLOYEE".equals(role)) {
                Integer empId = empRepo.findByUserId(currentUserId).map(Employee::getId).orElse(null);
                w.setEmployeeId(empId);
            } else {
                w.setEmployeeId(req.getEmployeeId());
            }
        }
        applyFields(w, req);
        w.setUpdatedAt(LocalDateTime.now());
        return ApiResponse.ok(reportRepo.save(w), req.getId() == null ? "创建成功" : "更新成功");
    }

    @Transactional
    public ApiResponse<Void> delete(Integer id, Integer currentUserId, String role) {
        WorkReport w = reportRepo.findById(id).orElseThrow(() -> new RuntimeException("工作汇报不存在"));
        if ("EMPLOYEE".equals(role)) {
            Integer empId = empRepo.findByUserId(currentUserId).map(Employee::getId).orElse(null);
            if (empId == null || !empId.equals(w.getEmployeeId())) {
                return ApiResponse.fail("无权删除他人工作汇报");
            }
            if (!"DRAFT".equals(w.getStatus())) {
                return ApiResponse.fail("已提交的汇报不可删除，请先撤回");
            }
        }
        reportRepo.delete(w);
        return ApiResponse.ok(null, "删除成功");
    }

    @Transactional
    public ApiResponse<WorkReport> submit(Integer id, Integer currentUserId, String role) {
        WorkReport w = reportRepo.findById(id).orElseThrow(() -> new RuntimeException("工作汇报不存在"));
        if ("EMPLOYEE".equals(role)) {
            Integer empId = empRepo.findByUserId(currentUserId).map(Employee::getId).orElse(null);
            if (empId == null || !empId.equals(w.getEmployeeId())) {
                return ApiResponse.fail("无权提交他人工作汇报");
            }
        }
        if (!"DRAFT".equals(w.getStatus())) {
            return ApiResponse.fail("仅草稿状态可提交");
        }
        w.setStatus("SUBMITTED");
        w.setSubmittedAt(LocalDateTime.now());
        w.setUpdatedAt(LocalDateTime.now());
        return ApiResponse.ok(reportRepo.save(w), "已提交");
    }

    @Transactional
    public ApiResponse<WorkReport> review(Integer id, String action, String comment, Integer reviewerUserId) {
        WorkReport w = reportRepo.findById(id).orElseThrow(() -> new RuntimeException("工作汇报不存在"));
        if (!"SUBMITTED".equals(w.getStatus())) {
            return ApiResponse.fail("仅已提交的汇报可审阅");
        }
        if (!"CONFIRMED".equals(action) && !"REJECTED".equals(action)) {
            return ApiResponse.fail("审阅动作必须是 CONFIRMED 或 REJECTED");
        }
        w.setStatus(action);
        w.setReviewerUserId(reviewerUserId);
        w.setReviewedAt(LocalDateTime.now());
        w.setReviewComment(comment);
        w.setUpdatedAt(LocalDateTime.now());
        return ApiResponse.ok(reportRepo.save(w), "审阅完成");
    }

    /**
     * 聚合：按员工和日期范围统计工时 / 汇报数（评价时可作为参考）
     */
    public ApiResponse<java.util.Map<String, Object>> stats(Integer employeeId, LocalDate start, LocalDate end) {
        if (start == null) start = LocalDate.now().minusDays(30);
        if (end == null) end = LocalDate.now();
        List<WorkReport> list = employeeId != null
                ? reportRepo.findByEmployeeIdAndDateRange(employeeId, start, end)
                : reportRepo.findByDateRange(start, end);
        double totalHours = list.stream().filter(r -> r.getHours() != null).mapToDouble(WorkReport::getHours).sum();
        int total = list.size();
        int submitted = (int) list.stream().filter(r -> !"DRAFT".equals(r.getStatus())).count();
        int confirmed = (int) list.stream().filter(r -> "CONFIRMED".equals(r.getStatus())).count();
        java.util.Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("totalReports", total);
        result.put("submittedReports", submitted);
        result.put("confirmedReports", confirmed);
        result.put("totalHours", totalHours);
        result.put("start", start);
        result.put("end", end);
        result.put("reports", list);
        return ApiResponse.ok(result);
    }

    private void validateRequest(WorkReportRequest req) {
        if (req.getEmployeeId() == null) {
            throw new RuntimeException("员工 ID 必填");
        }
        if (req.getType() == null || (!"DAILY".equals(req.getType()) && !"WEEKLY".equals(req.getType()))) {
            throw new RuntimeException("type 必须是 DAILY 或 WEEKLY");
        }
        if (req.getReportDate() == null) {
            throw new RuntimeException("汇报日期必填");
        }
        if (req.getCompletion() != null && (req.getCompletion() < 0 || req.getCompletion() > 100)) {
            throw new RuntimeException("完成度必须在 0-100 之间");
        }
        if (req.getContent() != null && req.getContent().length() > 2000) {
            throw new RuntimeException("工作内容不能超过 2000 字");
        }
    }

    private void applyFields(WorkReport w, WorkReportRequest req) {
        if (req.getCycleId() != null) w.setCycleId(req.getCycleId());
        if (req.getGoalId() != null) w.setGoalId(req.getGoalId());
        if (req.getType() != null) w.setType(req.getType());
        if (req.getReportDate() != null) w.setReportDate(req.getReportDate());
        if (req.getContent() != null) w.setContent(req.getContent());
        if (req.getNextPlan() != null) w.setNextPlan(req.getNextPlan());
        if (req.getProblems() != null) w.setProblems(req.getProblems());
        if (req.getHours() != null) w.setHours(req.getHours());
        if (req.getCompletion() != null) w.setCompletion(req.getCompletion());
    }

    private void ensureEditable(WorkReport w, Integer currentUserId, String role) {
        if ("EMPLOYEE".equals(role)) {
            Integer empId = empRepo.findByUserId(currentUserId).map(Employee::getId).orElse(null);
            if (empId == null || !empId.equals(w.getEmployeeId())) {
                throw new RuntimeException("无权修改他人工作汇报");
            }
            if (!"DRAFT".equals(w.getStatus()) && !"REJECTED".equals(w.getStatus())) {
                throw new RuntimeException("仅草稿或已退回状态可编辑");
            }
        }
    }
}
