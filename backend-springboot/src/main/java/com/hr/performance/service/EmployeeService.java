package com.hr.performance.service;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.dto.PageResponse;
import com.hr.performance.entity.Department;
import com.hr.performance.entity.Employee;
import com.hr.performance.entity.User;
import com.hr.performance.repository.DepartmentRepository;
import com.hr.performance.repository.EmployeeRepository;
import com.hr.performance.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class EmployeeService {

    @Autowired private EmployeeRepository empRepo;
    @Autowired private DepartmentRepository deptRepo;
    @Autowired private UserRepository userRepo;
    @Autowired private PasswordEncoder encoder;
    @Autowired private PermissionService permissionService;

    public ApiResponse<PageResponse<Employee>> list(Integer deptId, String keyword, int page, int pageSize, Integer userId, String role) {
        Specification<Employee> spec = (root, query, cb) -> {
            var predicates = cb.conjunction();
            if (deptId != null) predicates = cb.and(predicates, cb.equal(root.get("departmentId"), deptId));
            if (keyword != null && !keyword.isBlank()) {
                predicates = cb.and(predicates, cb.or(
                    cb.like(root.get("employeeNo"), "%" + keyword + "%"),
                    cb.like(root.join("user").get("name"), "%" + keyword + "%")
                ));
            }
            predicates = cb.and(predicates, permissionService.employeeSpec(userId, role).toPredicate(root, query, cb));
            return predicates;
        };
        Page<Employee> result = empRepo.findAll(spec, PageRequest.of(page - 1, pageSize));
        return ApiResponse.ok(new PageResponse<>(result.getContent(), result.getTotalElements(), page, pageSize));
    }

    public ApiResponse<Employee> getById(Integer id) {
        return ApiResponse.ok(empRepo.findById(id).orElseThrow(() -> new RuntimeException("员工不存在")));
    }

    @Transactional
    public ApiResponse<Employee> create(Map<String, Object> body) {
        // 必填预检：在进入 SQL 前用具体字段名拦下，避免落到 NOT NULL 兜底消息
        // —— 用户反馈 2026-07-17：添加员工"数据冲突"消息太笼统，需要看到具体字段
        String email = (String) body.get("email");
        if (email == null || email.isBlank()) throw new RuntimeException("email 不能为空");
        if (userRepo.existsByEmail(email)) throw new RuntimeException("邮箱已被使用");
        if (body.get("password") == null || ((String) body.get("password")).isBlank()) throw new RuntimeException("password 不能为空");
        if (body.get("name") == null || ((String) body.get("name")).isBlank()) throw new RuntimeException("name 不能为空");
        String empNo = (String) body.get("employeeNo");
        if (empNo == null || empNo.isBlank()) {
            throw new RuntimeException("employeeNo 不能为空");
        }
        if (empRepo.existsByEmployeeNo(empNo)) throw new RuntimeException("工号已存在");
        if (body.get("position") == null || ((String) body.get("position")).isBlank()) throw new RuntimeException("position 不能为空");
        if (body.get("level") == null || ((String) body.get("level")).isBlank()) throw new RuntimeException("level 不能为空");
        if (body.get("entryDate") == null) throw new RuntimeException("entryDate 不能为空");

        User user = new User();
        user.setEmail(email);
        user.setPassword(encoder.encode((String) body.get("password")));
        user.setName((String) body.get("name"));
        user.setRole("EMPLOYEE");
        user = userRepo.save(user);

        Employee emp = new Employee();
        emp.setUserId(user.getId());
        emp.setEmployeeNo(empNo);
        if (body.get("departmentId") != null) emp.setDepartmentId(((Number) body.get("departmentId")).intValue());
        emp.setPosition((String) body.get("position"));
        emp.setLevel((String) body.get("level"));
        emp.setEntryDate(LocalDateTime.parse((String) body.get("entryDate") + "T00:00:00"));
        emp.setPhone((String) body.get("phone"));
        if (body.get("managerId") != null) emp.setManagerId(((Number) body.get("managerId")).intValue());
        return ApiResponse.ok(empRepo.save(emp), "创建成功");
    }

    @Transactional
    public ApiResponse<Employee> update(Integer id, Map<String, Object> body) {
        Employee emp = empRepo.findById(id).orElseThrow(() -> new RuntimeException("员工不存在"));
        if (body.get("departmentId") != null) emp.setDepartmentId(((Number) body.get("departmentId")).intValue());
        if (body.get("position") != null) emp.setPosition((String) body.get("position"));
        if (body.get("level") != null) emp.setLevel((String) body.get("level"));
        if (body.get("phone") != null) emp.setPhone((String) body.get("phone"));
        if (body.get("potentialScore") != null) {
            Object ps = body.get("potentialScore");
            if (ps instanceof Number) {
                emp.setPotentialScore(((Number) ps).doubleValue());
            } else {
                try {
                    emp.setPotentialScore(Double.parseDouble(ps.toString()));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("潜力分必须是数字");
                }
            }
        }
        if (body.get("managerId") != null) emp.setManagerId(((Number) body.get("managerId")).intValue());
        return ApiResponse.ok(empRepo.save(emp), "更新成功");
    }

    @Transactional
    public ApiResponse<Void> delete(Integer id) {
        Employee emp = empRepo.findById(id).orElseThrow(() -> new RuntimeException("员工不存在"));
        empRepo.delete(emp);
        userRepo.deleteById(emp.getUserId());
        return ApiResponse.ok(null, "删除成功");
    }

    public ApiResponse<List<Department>> listDepartments() {
        return ApiResponse.ok(deptRepo.findAll());
    }

    @Transactional
    public ApiResponse<Department> createDepartment(Map<String, Object> body) {
        Department d = new Department();
        d.setName((String) body.get("name"));
        d.setDescription((String) body.get("description"));
        if (body.get("managerId") != null) d.setManagerId(((Number) body.get("managerId")).intValue());
        return ApiResponse.ok(deptRepo.save(d), "创建成功");
    }

    @Transactional
    public ApiResponse<Department> updateDepartment(Integer id, Map<String, Object> body) {
        Department d = deptRepo.findById(id).orElseThrow(() -> new RuntimeException("部门不存在"));
        if (body.get("name") != null) d.setName((String) body.get("name"));
        if (body.containsKey("description")) d.setDescription((String) body.get("description"));
        if (body.containsKey("managerId")) d.setManagerId(body.get("managerId") != null ? ((Number) body.get("managerId")).intValue() : null);
        return ApiResponse.ok(deptRepo.save(d), "更新成功");
    }

    @Transactional
    public ApiResponse<Void> deleteDepartment(Integer id) {
        if (empRepo.countByDepartmentId(id) > 0) throw new RuntimeException("该部门下仍有员工，无法删除");
        deptRepo.deleteById(id);
        return ApiResponse.ok(null, "删除成功");
    }
}
