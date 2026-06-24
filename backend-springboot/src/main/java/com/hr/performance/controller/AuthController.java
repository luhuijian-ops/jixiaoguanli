package com.hr.performance.controller;

import com.hr.performance.dto.*;
import com.hr.performance.service.AuthService;
import com.hr.performance.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "认证管理", description = "登录、注册、获取当前用户")
public class AuthController {

    @Autowired private AuthService authService;
    @Autowired private JwtUtil jwtUtil;

    @PostMapping("/login")
    @Operation(summary = "用户登录")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }

    @PostMapping("/register")
    @Operation(summary = "用户注册")
    public ResponseEntity<ApiResponse<LoginResponse>> register(@Valid @RequestBody RegisterRequest req) {
        return ResponseEntity.ok(authService.register(req));
    }

    @GetMapping("/me")
    @Operation(summary = "获取当前登录用户信息")
    public ResponseEntity<ApiResponse<UserDto>> getMe(@RequestHeader("Authorization") String auth) {
        String token = auth.substring(7);
        return ResponseEntity.ok(authService.getMe(jwtUtil.getUserId(token)));
    }

    @PostMapping("/change-password")
    @Operation(summary = "修改当前登录用户自己的密码（强制从 JWT 取 userId）")
    public ResponseEntity<ApiResponse<Void>> changePassword(@RequestBody ChangePasswordRequest req,
                                                            @RequestHeader("Authorization") String auth) {
        String token = auth.substring(7);
        Integer userId = jwtUtil.getUserId(token);
        return ResponseEntity.ok(authService.changePassword(userId, req));
    }
}
