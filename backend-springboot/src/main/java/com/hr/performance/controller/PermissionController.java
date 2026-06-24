package com.hr.performance.controller;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.entity.DataPermission;
import com.hr.performance.entity.User;
import com.hr.performance.repository.DataPermissionRepository;
import com.hr.performance.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name = "数据权限", description = "数据权限配置")
public class PermissionController {

    @Autowired private DataPermissionRepository dataPermRepo;
    @Autowired private UserRepository userRepo;

    @GetMapping("/data-permissions")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "数据权限列表")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> list() {
        List<DataPermission> permissions = dataPermRepo.findAll();
        List<Map<String, Object>> result = new ArrayList<>();
        for (DataPermission dp : permissions) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", dp.getId());
            item.put("userId", dp.getUserId());
            item.put("userName", userRepo.findById(dp.getUserId()).map(User::getName).orElse(""));
            item.put("scope", dp.getScope());
            item.put("createdAt", dp.getCreatedAt());
            item.put("updatedAt", dp.getUpdatedAt());
            result.add(item);
        }
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @PostMapping("/data-permissions")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "保存数据权限")
    public ResponseEntity<ApiResponse<DataPermission>> save(@RequestBody Map<String, Object> body) {
        Integer userId = ((Number) body.get("userId")).intValue();
        String scope = (String) body.get("scope");
        if (!List.of("SELF", "SUBORDINATES", "DEPARTMENT").contains(scope)) {
            return ResponseEntity.ok(ApiResponse.fail("非法的数据范围"));
        }
        DataPermission dp = dataPermRepo.findByUserId(userId).orElse(new DataPermission());
        dp.setUserId(userId);
        dp.setScope(scope);
        dp.setUpdatedAt(LocalDateTime.now());
        return ResponseEntity.ok(ApiResponse.ok(dataPermRepo.save(dp), "保存成功"));
    }
}
