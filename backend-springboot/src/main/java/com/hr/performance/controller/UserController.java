package com.hr.performance.controller;

import com.hr.performance.dto.*;
import com.hr.performance.service.UserService;
import com.hr.performance.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 后台用户管理 REST 接口(增删改查 + 启停用 + 重置密码)。
 * 仅 ADMIN / HR 角色可写;任意已登录用户可读(供其他页面选择用户)。
 */
@RestController
@RequestMapping("/api/users")
@Tag(name = "用户管理", description = "后台用户 CRUD / 启停用 / 重置密码")
public class UserController {

    @Autowired private UserService userService;
    @Autowired private JwtUtil jwtUtil;

    @GetMapping
    @Operation(summary = "用户列表(分页 + 关键字 + 角色)")
    public ResponseEntity<ApiResponse<PageResponse<UserDto>>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ResponseEntity.ok(userService.list(keyword, role, page, pageSize));
    }

    @GetMapping("/{id}")
    @Operation(summary = "用户详情")
    public ResponseEntity<ApiResponse<UserDto>> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(userService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "创建用户")
    public ResponseEntity<ApiResponse<UserDto>> create(@RequestBody UserRequest req) {
        return ResponseEntity.ok(userService.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "更新用户(邮箱/姓名/角色/头像)")
    public ResponseEntity<ApiResponse<UserDto>> update(@PathVariable Integer id, @RequestBody UserRequest req) {
        return ResponseEntity.ok(userService.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "删除用户(限 ADMIN)")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Integer id,
                                                    @RequestHeader("Authorization") String auth) {
        Integer currentUserId = jwtUtil.getUserId(auth.substring(7));
        return ResponseEntity.ok(userService.delete(id, currentUserId));
    }

    @PutMapping("/{id}/toggle-active")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "启用/禁用用户")
    public ResponseEntity<ApiResponse<UserDto>> toggleActive(@PathVariable Integer id) {
        return ResponseEntity.ok(userService.toggleActive(id));
    }

    @PutMapping("/{id}/password")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "重置用户密码(限 ADMIN)")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@PathVariable Integer id,
                                                           @RequestBody ResetPasswordRequest req) {
        return ResponseEntity.ok(userService.resetPassword(id, req.getNewPassword()));
    }
}
