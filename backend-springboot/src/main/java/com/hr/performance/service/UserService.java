package com.hr.performance.service;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.dto.PageResponse;
import com.hr.performance.dto.UserDto;
import com.hr.performance.dto.UserRequest;
import com.hr.performance.entity.User;
import com.hr.performance.repository.EmployeeRepository;
import com.hr.performance.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * 后台用户管理服务(增删改查 + 启停用 + 重置密码)。
 * 区别于 AuthService(注册/登录/自改密),职责单一。
 */
@Service
public class UserService {

    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "HR", "MANAGER", "EMPLOYEE");

    @Autowired private UserRepository userRepo;
    @Autowired private EmployeeRepository empRepo;
    @Autowired private PasswordEncoder encoder;

    public ApiResponse<PageResponse<UserDto>> list(String keyword, String role, int page, int pageSize) {
        Specification<User> spec = (root, query, cb) -> {
            var p = cb.conjunction();
            if (role != null && !role.isBlank() && ALLOWED_ROLES.contains(role)) {
                p = cb.and(p, cb.equal(root.get("role"), role));
            }
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword.trim() + "%";
                p = cb.and(p, cb.or(
                        cb.like(root.get("email"), like),
                        cb.like(root.get("name"), like)
                ));
            }
            return p;
        };
        Page<User> result = userRepo.findAll(spec, PageRequest.of(Math.max(0, page - 1), pageSize));
        List<UserDto> dtoList = result.getContent().stream().map(this::toDto).toList();
        return ApiResponse.ok(new PageResponse<>(dtoList, result.getTotalElements(), page, pageSize));
    }

    public ApiResponse<UserDto> getById(Integer id) {
        User u = userRepo.findById(id).orElseThrow(() -> new RuntimeException("用户不存在"));
        return ApiResponse.ok(toDto(u));
    }

    @Transactional
    public ApiResponse<UserDto> create(UserRequest req) {
        if (req == null) throw new RuntimeException("请求体不能为空");
        if (req.getEmail() == null || req.getEmail().isBlank() || !req.getEmail().contains("@")) {
            throw new RuntimeException("请输入有效邮箱");
        }
        if (req.getName() == null || req.getName().isBlank()) {
            throw new RuntimeException("请输入姓名");
        }
        if (req.getPassword() == null || req.getPassword().length() < 6) {
            throw new RuntimeException("密码至少 6 位");
        }
        String role = req.getRole() == null || req.getRole().isBlank() ? "EMPLOYEE" : req.getRole().toUpperCase();
        if (!ALLOWED_ROLES.contains(role)) {
            throw new RuntimeException("角色必须是 ADMIN/HR/MANAGER/EMPLOYEE 之一");
        }
        if (userRepo.existsByEmail(req.getEmail())) {
            throw new RuntimeException("邮箱已被使用");
        }
        User u = new User();
        u.setEmail(req.getEmail().trim());
        u.setName(req.getName().trim());
        u.setRole(role);
        u.setPassword(encoder.encode(req.getPassword()));
        u.setAvatar(req.getAvatar());
        u.setIsActive(true);
        return ApiResponse.ok(toDto(userRepo.save(u)), "创建成功");
    }

    @Transactional
    public ApiResponse<UserDto> update(Integer id, UserRequest req) {
        if (req == null) throw new RuntimeException("请求体不能为空");
        User u = userRepo.findById(id).orElseThrow(() -> new RuntimeException("用户不存在"));

        if (req.getEmail() != null && !req.getEmail().isBlank()) {
            if (!req.getEmail().contains("@")) throw new RuntimeException("邮箱格式无效");
            String newEmail = req.getEmail().trim();
            if (!newEmail.equals(u.getEmail()) && userRepo.existsByEmailAndIdNot(newEmail, id)) {
                throw new RuntimeException("邮箱已被其他用户使用");
            }
            u.setEmail(newEmail);
        }
        if (req.getName() != null && !req.getName().isBlank()) {
            u.setName(req.getName().trim());
        }
        if (req.getRole() != null && !req.getRole().isBlank()) {
            String role = req.getRole().toUpperCase();
            if (!ALLOWED_ROLES.contains(role)) {
                throw new RuntimeException("角色必须是 ADMIN/HR/MANAGER/EMPLOYEE 之一");
            }
            u.setRole(role);
        }
        if (req.getAvatar() != null) {
            u.setAvatar(req.getAvatar());
        }
        return ApiResponse.ok(toDto(userRepo.save(u)), "更新成功");
    }

    @Transactional
    public ApiResponse<Void> delete(Integer id, Integer currentUserId) {
        if (id.equals(currentUserId)) {
            throw new RuntimeException("不能删除自己");
        }
        User u = userRepo.findById(id).orElseThrow(() -> new RuntimeException("用户不存在"));
        if (empRepo.findByUserId(id).isPresent()) {
            throw new RuntimeException("该用户已关联员工,无法删除");
        }
        userRepo.delete(u);
        return ApiResponse.ok(null, "删除成功");
    }

    @Transactional
    public ApiResponse<UserDto> toggleActive(Integer id) {
        User u = userRepo.findById(id).orElseThrow(() -> new RuntimeException("用户不存在"));
        u.setIsActive(!Boolean.TRUE.equals(u.getIsActive()));
        return ApiResponse.ok(toDto(userRepo.save(u)), u.getIsActive() ? "已启用" : "已禁用");
    }

    @Transactional
    public ApiResponse<Void> resetPassword(Integer id, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new RuntimeException("新密码至少 6 位");
        }
        User u = userRepo.findById(id).orElseThrow(() -> new RuntimeException("用户不存在"));
        u.setPassword(encoder.encode(newPassword));
        userRepo.save(u);
        return ApiResponse.ok(null, "密码已重置");
    }

    private UserDto toDto(User u) {
        UserDto d = new UserDto();
        d.setId(u.getId());
        d.setEmail(u.getEmail());
        d.setName(u.getName());
        d.setRole(u.getRole());
        d.setAvatar(u.getAvatar());
        d.setIsActive(u.getIsActive());
        return d;
    }
}
