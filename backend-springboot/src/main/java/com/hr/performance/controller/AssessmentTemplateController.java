package com.hr.performance.controller;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.entity.AssessmentTemplate;
import com.hr.performance.entity.CycleTemplate;
import com.hr.performance.service.AssessmentTemplateService;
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
@Tag(name = "考核模板", description = "考核模板管理")
public class AssessmentTemplateController {

    @Autowired private AssessmentTemplateService templateService;
    @Autowired private JwtUtil jwtUtil;

    @GetMapping("/assessment-templates")
    @Operation(summary = "模板列表")
    public ResponseEntity<ApiResponse<List<AssessmentTemplate>>> list(@RequestParam(required = false) String position) {
        return ResponseEntity.ok(templateService.list(position));
    }

    @GetMapping("/assessment-templates/{id}")
    @Operation(summary = "模板详情")
    public ResponseEntity<ApiResponse<AssessmentTemplate>> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(templateService.getById(id));
    }

    @PostMapping("/assessment-templates")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "创建模板")
    public ResponseEntity<ApiResponse<AssessmentTemplate>> create(@RequestBody Map<String, Object> body,
                                                                          @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(templateService.create(body, jwtUtil.getUserId(auth.substring(7))));
    }

    @PutMapping("/assessment-templates/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "更新模板")
    public ResponseEntity<ApiResponse<AssessmentTemplate>> update(@PathVariable Integer id,
                                                                          @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(templateService.update(id, body));
    }

    @DeleteMapping("/assessment-templates/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "删除模板")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Integer id) {
        return ResponseEntity.ok(templateService.delete(id));
    }

    @PostMapping("/cycles/{cycleId}/apply-templates")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "应用模板到周期")
    public ResponseEntity<ApiResponse<Void>> applyToCycle(@PathVariable Integer cycleId,
                                                                 @RequestBody Map<String, Integer> body) {
        return ResponseEntity.ok(templateService.applyToCycle(cycleId, body));
    }

    @GetMapping("/cycles/{cycleId}/templates")
    @Operation(summary = "周期已绑定模板")
    public ResponseEntity<ApiResponse<List<CycleTemplate>>> listCycleTemplates(@PathVariable Integer cycleId) {
        return ResponseEntity.ok(templateService.listCycleTemplates(cycleId));
    }

    @PostMapping("/cycles/{cycleId}/generate-goals")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "根据模板生成目标")
    public ResponseEntity<ApiResponse<Void>> generateGoals(@PathVariable Integer cycleId) {
        return ResponseEntity.ok(templateService.generateGoalsFromTemplate(cycleId));
    }
}
