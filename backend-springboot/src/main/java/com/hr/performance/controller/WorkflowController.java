package com.hr.performance.controller;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.dto.WorkflowDefinitionRequest;
import com.hr.performance.dto.WorkflowTaskActionResult;
import com.hr.performance.dto.WorkflowTaskDetailResult;
import com.hr.performance.entity.WorkflowInstance;
import com.hr.performance.entity.WorkflowTask;
import com.hr.performance.repository.WorkflowTaskRepository;
import com.hr.performance.service.workflow.WorkflowDefinitionService;
import com.hr.performance.service.workflow.WorkflowEngineService;
import com.hr.performance.service.workflow.WorkflowTaskService;
import com.hr.performance.util.JwtUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class WorkflowController {

    @Autowired private WorkflowDefinitionService definitionService;
    @Autowired private WorkflowEngineService engineService;
    @Autowired private WorkflowTaskService taskService;
    @Autowired private WorkflowTaskRepository taskRepo;
    @Autowired private JwtUtil jwtUtil;

    private Integer getUserId(String auth) {
        if (auth == null || !auth.startsWith("Bearer ") || auth.length() <= 7) {
            throw new RuntimeException("Authorization 头格式错误");
        }
        return jwtUtil.getUserId(auth.substring(7));
    }

    private String getRole(String auth) {
        if (auth == null || !auth.startsWith("Bearer ") || auth.length() <= 7) {
            return null;
        }
        return jwtUtil.getRole(auth.substring(7));
    }

    private boolean isAdminOrHr(String role) {
        return "ADMIN".equals(role) || "HR".equals(role);
    }

    @GetMapping("/workflow-definitions")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<?>> listDefinitions(@RequestParam(required = false) String workflowType) {
        return ResponseEntity.ok(definitionService.list(workflowType));
    }

    @GetMapping("/workflow-definitions/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<?>> getDefinition(@PathVariable Integer id) {
        return ResponseEntity.ok(definitionService.getById(id));
    }

    @PostMapping("/workflow-definitions")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<?>> createDefinition(@Valid @RequestBody WorkflowDefinitionRequest request) {
        return ResponseEntity.ok(definitionService.save(request));
    }

    @PutMapping("/workflow-definitions/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<?>> updateDefinition(@PathVariable Integer id,
                                                       @Valid @RequestBody WorkflowDefinitionRequest request) {
        request.setId(id);
        return ResponseEntity.ok(definitionService.save(request));
    }

    @DeleteMapping("/workflow-definitions/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<Void>> deleteDefinition(@PathVariable Integer id) {
        return ResponseEntity.ok(definitionService.delete(id));
    }

    @GetMapping("/my-workflow-tasks")
    public ResponseEntity<ApiResponse<?>> listMyTasks(@RequestParam(required = false) String status,
                                                  @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(taskService.listMyTasks(getUserId(auth), status));
    }

    @GetMapping("/workflow-tasks/{id}")
    public ResponseEntity<ApiResponse<WorkflowTaskDetailResult>> getTaskDetail(@PathVariable Integer id,
                                                   @RequestHeader("Authorization") String auth) {
        Integer userId = getUserId(auth);
        String role = getRole(auth);
        WorkflowTask task = taskRepo.findById(id).orElse(null);
        if (task == null) {
            return ResponseEntity.ok(ApiResponse.fail("任务不存在"));
        }
        if (!task.getAssigneeId().equals(userId) && !isAdminOrHr(role)) {
            return ResponseEntity.ok(ApiResponse.fail("无权查看该任务"));
        }
        return ResponseEntity.ok(taskService.getTaskDetail(id));
    }

    @GetMapping("/workflow-instances")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<?>> getInstances(@RequestParam String workflowType,
                                                     @RequestParam String businessKey) {
        return ResponseEntity.ok(ApiResponse.ok(
                engineService.getInstancesByBusinessKey(workflowType, businessKey)));
    }

    @PostMapping("/workflow-tasks/{id}/approve")
    public ResponseEntity<ApiResponse<WorkflowTaskActionResult>> approve(@PathVariable Integer id,
                                                  @RequestBody Map<String, String> body,
                                                  @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(ApiResponse.ok(
                engineService.approve(id, getUserId(auth), body.get("comment")),
                "审批通过"));
    }

    @PostMapping("/workflow-tasks/{id}/reject")
    public ResponseEntity<ApiResponse<WorkflowTaskActionResult>> reject(@PathVariable Integer id,
                                                 @RequestBody Map<String, String> body,
                                                 @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(ApiResponse.ok(
                engineService.reject(id, getUserId(auth), body.get("comment")),
                "已驳回"));
    }

    @PostMapping("/workflow-instances")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<WorkflowInstance>> startInstance(@RequestBody Map<String, Object> body,
                                                                               @RequestHeader("Authorization") String auth) {
        String workflowType = (String) body.get("workflowType");
        String businessKey = (String) body.get("businessKey");
        String businessTitle = (String) body.get("businessTitle");
        @SuppressWarnings("unchecked")
        Map<String, Object> context = (Map<String, Object>) body.get("context");
        return ResponseEntity.ok(ApiResponse.ok(
                engineService.startInstance(workflowType, businessKey, businessTitle, getUserId(auth), context),
                "流程启动成功"));
    }
}
