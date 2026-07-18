package com.hr.performance.controller;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.dto.WorkReportRequest;
import com.hr.performance.entity.WorkReport;
import com.hr.performance.service.WorkReportService;
import com.hr.performance.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 工作汇报（日报 / 周报）REST 接口
 */
@RestController
@RequestMapping("/api/work-reports")
@Tag(name = "工作汇报", description = "日报 / 周报 提交、审阅、统计")
public class WorkReportController {

    @Autowired private WorkReportService reportService;
    @Autowired private JwtUtil jwtUtil;

    @GetMapping
    @Operation(summary = "工作汇报列表")
    public ResponseEntity<ApiResponse<List<WorkReport>>> list(
            @RequestParam(required = false) Integer employeeId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer goalId,
            @RequestParam(required = false) Integer cycleId,
            @RequestHeader("Authorization") String auth) {
        Integer userId = jwtUtil.getUserId(auth.substring(7));
        String role = jwtUtil.getRole(auth.substring(7));
        return ResponseEntity.ok(reportService.list(employeeId, type, goalId, cycleId, status, userId, role));
    }

    @GetMapping("/{id}")
    @Operation(summary = "工作汇报详情")
    public ResponseEntity<ApiResponse<WorkReport>> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(reportService.getById(id));
    }

    @PostMapping
    @Operation(summary = "创建 / 更新 工作汇报（id 为空则创建）")
    public ResponseEntity<ApiResponse<WorkReport>> save(@RequestBody WorkReportRequest body,
                                                       @RequestHeader("Authorization") String auth) {
        Integer userId = jwtUtil.getUserId(auth.substring(7));
        String role = jwtUtil.getRole(auth.substring(7));
        return ResponseEntity.ok(reportService.createOrUpdate(body, userId, role));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除工作汇报（仅草稿可删）")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Integer id,
                                                    @RequestHeader("Authorization") String auth) {
        Integer userId = jwtUtil.getUserId(auth.substring(7));
        String role = jwtUtil.getRole(auth.substring(7));
        return ResponseEntity.ok(reportService.delete(id, userId, role));
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "提交工作汇报（草稿 -> 已提交）")
    public ResponseEntity<ApiResponse<WorkReport>> submit(@PathVariable Integer id,
                                                          @RequestHeader("Authorization") String auth) {
        Integer userId = jwtUtil.getUserId(auth.substring(7));
        String role = jwtUtil.getRole(auth.substring(7));
        return ResponseEntity.ok(reportService.submit(id, userId, role));
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER')")
    @Operation(summary = "审阅工作汇报（CONFIRMED / REJECTED）")
    public ResponseEntity<ApiResponse<WorkReport>> review(@PathVariable Integer id,
                                                           @RequestBody Map<String, Object> body,
                                                           @RequestHeader("Authorization") String auth) {
        Integer userId = jwtUtil.getUserId(auth.substring(7));
        String action = (String) body.get("action");
        String comment = (String) body.get("comment");
        return ResponseEntity.ok(reportService.review(id, action, comment, userId));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN','HR','MANAGER')")
    @Operation(summary = "工时 / 汇报数统计（评价时作为参考）")
    public ResponseEntity<ApiResponse<Map<String, Object>>> stats(
            @RequestParam(required = false) Integer employeeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseEntity.ok(reportService.stats(employeeId, start, end));
    }
}
