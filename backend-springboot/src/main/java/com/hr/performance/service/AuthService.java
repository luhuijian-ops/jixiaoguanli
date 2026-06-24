package com.hr.performance.service;

import com.hr.performance.dto.*;
import com.hr.performance.entity.Employee;
import com.hr.performance.entity.User;
import com.hr.performance.repository.EmployeeRepository;
import com.hr.performance.repository.UserRepository;
import com.hr.performance.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    @Autowired private UserRepository userRepo;
    @Autowired private EmployeeRepository employeeRepo;
    @Autowired private PasswordEncoder encoder;
    @Autowired private JwtUtil jwtUtil;

    public ApiResponse<LoginResponse> login(LoginRequest req) {
        User user = userRepo.findByEmail(req.getEmail())
                .orElseThrow(() -> new RuntimeException("邮箱或密码错误"));
        if (!user.getIsActive()) throw new RuntimeException("邮箱或密码错误");
        if (!encoder.matches(req.getPassword(), user.getPassword())) throw new RuntimeException("邮箱或密码错误");

        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole());
        LoginResponse res = new LoginResponse();
        res.setToken(token);
        res.setUser(toDto(user));
        return ApiResponse.ok(res, "登录成功");
    }

    @Transactional
    public ApiResponse<LoginResponse> register(RegisterRequest req) {
        if (userRepo.existsByEmail(req.getEmail())) throw new RuntimeException("邮箱已被注册");

        User user = new User();
        user.setEmail(req.getEmail());
        user.setPassword(encoder.encode(req.getPassword()));
        user.setName(req.getName());
        user.setRole(req.getRole() != null ? req.getRole() : "EMPLOYEE");
        user = userRepo.save(user);

        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole());
        LoginResponse res = new LoginResponse();
        res.setToken(token);
        res.setUser(toDto(user));
        return ApiResponse.ok(res, "注册成功");
    }

    public ApiResponse<UserDto> getMe(Integer userId) {
        User user = userRepo.findById(userId).orElseThrow(() -> new RuntimeException("用户不存在"));
        return ApiResponse.ok(toDto(user));
    }

    /**
     * 修改当前登录用户自己的密码。
     * userId 由 Controller 从 JWT 中解析，禁止外部传入，避免越权。
     */
    @Transactional
    public ApiResponse<Void> changePassword(Integer userId, ChangePasswordRequest req) {
        if (req == null
                || req.getOldPassword() == null || req.getOldPassword().isBlank()
                || req.getNewPassword() == null || req.getNewPassword().isBlank()
                || req.getConfirmPassword() == null || req.getConfirmPassword().isBlank()) {
            throw new RuntimeException("请填写完整密码信息");
        }
        if (req.getNewPassword().length() < 6) {
            throw new RuntimeException("新密码长度至少 6 位");
        }
        if (!req.getNewPassword().equals(req.getConfirmPassword())) {
            throw new RuntimeException("两次输入的新密码不一致");
        }
        if (req.getOldPassword().equals(req.getNewPassword())) {
            throw new RuntimeException("新密码不能与旧密码相同");
        }

        User user = userRepo.findById(userId).orElseThrow(() -> new RuntimeException("用户不存在"));
        if (!encoder.matches(req.getOldPassword(), user.getPassword())) {
            throw new RuntimeException("旧密码不正确");
        }

        user.setPassword(encoder.encode(req.getNewPassword()));
        userRepo.save(user);
        return ApiResponse.ok(null, "密码修改成功，请使用新密码重新登录");
    }

    private UserDto toDto(User u) {
        UserDto d = new UserDto();
        d.setId(u.getId());
        d.setEmail(u.getEmail());
        d.setName(u.getName());
        d.setRole(u.getRole());
        d.setAvatar(u.getAvatar());
        return d;
    }
}
