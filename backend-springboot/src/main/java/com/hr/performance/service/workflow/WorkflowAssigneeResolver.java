package com.hr.performance.service.workflow;

import com.hr.performance.entity.Department;
import com.hr.performance.entity.Employee;
import com.hr.performance.entity.User;
import com.hr.performance.repository.DepartmentRepository;
import com.hr.performance.repository.EmployeeRepository;
import com.hr.performance.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class WorkflowAssigneeResolver {

    @Autowired private EmployeeRepository empRepo;
    @Autowired private DepartmentRepository deptRepo;
    @Autowired private UserRepository userRepo;

    public List<Integer> resolve(String assigneeType, String assigneeValue, Integer baseEmployeeId) {
        List<Integer> result = switch (assigneeType) {
            case "USER" -> resolveUser(parseInt(assigneeValue, "审批用户ID"));
            case "ROLE" -> resolveRole(assigneeValue);
            case "RELATIONSHIP" -> resolveRelationship(assigneeValue, baseEmployeeId);
            default -> throw new RuntimeException("不支持的审批人类型：" + assigneeType);
        };
        return result.stream().distinct().toList();
    }

    private List<Integer> resolveUser(Integer userId) {
        return userRepo.findById(userId)
                .map(u -> List.of(u.getId()))
                .orElse(Collections.emptyList());
    }

    private List<Integer> resolveRole(String role) {
        return userRepo.findByRole(role).stream()
                .map(User::getId)
                .toList();
    }

    private List<Integer> resolveRelationship(String relationship, Integer baseEmployeeId) {
        if (baseEmployeeId == null) {
            throw new RuntimeException("RELATIONSHIP 类型审批人需要提供基准员工ID");
        }
        Employee emp = empRepo.findById(baseEmployeeId)
                .orElseThrow(() -> new RuntimeException("基准员工不存在：" + baseEmployeeId));
        return switch (relationship) {
            case "DIRECT_MANAGER" -> directManagerUserId(emp);
            case "DEPT_MANAGER" -> deptManagerUserId(emp);
            case "VP" -> vpUserId(emp);
            default -> throw new RuntimeException("不支持的关系类型：" + relationship);
        };
    }

    private List<Integer> directManagerUserId(Employee emp) {
        Integer managerId = emp.getManagerId();
        if (managerId == null) {
            throw new RuntimeException("员工 " + emp.getId() + " 未设置直接上级");
        }
        Employee manager = empRepo.findById(managerId)
                .orElseThrow(() -> new RuntimeException("直接上级员工不存在：" + managerId));
        if (manager.getUserId() == null) {
            throw new RuntimeException("直接上级未绑定用户：" + managerId);
        }
        return List.of(manager.getUserId());
    }

    private List<Integer> deptManagerUserId(Employee emp) {
        Integer deptId = emp.getDepartmentId();
        if (deptId == null) {
            throw new RuntimeException("员工 " + emp.getId() + " 未设置部门");
        }
        Department dept = deptRepo.findById(deptId)
                .orElseThrow(() -> new RuntimeException("部门不存在：" + deptId));
        if (dept.getManagerId() == null) {
            throw new RuntimeException("部门 " + deptId + " 未设置负责人");
        }
        Employee manager = empRepo.findById(dept.getManagerId())
                .orElseThrow(() -> new RuntimeException("部门负责人员工不存在：" + dept.getManagerId()));
        if (manager.getUserId() == null) {
            throw new RuntimeException("部门负责人未绑定用户：" + manager.getId());
        }
        return List.of(manager.getUserId());
    }

    private List<Integer> vpUserId(Employee emp) {
        Integer deptId = emp.getDepartmentId();
        if (deptId == null) {
            throw new RuntimeException("员工 " + emp.getId() + " 未设置部门");
        }
        Department dept = deptRepo.findById(deptId)
                .orElseThrow(() -> new RuntimeException("部门不存在：" + deptId));
        if (dept.getParentId() == null) {
            throw new RuntimeException("员工所在部门无上级部门，无法解析副总");
        }
        Department parent = deptRepo.findById(dept.getParentId())
                .orElseThrow(() -> new RuntimeException("上级部门不存在：" + dept.getParentId()));
        if (parent.getManagerId() == null) {
            throw new RuntimeException("上级部门未设置负责人：" + parent.getId());
        }
        Employee manager = empRepo.findById(parent.getManagerId())
                .orElseThrow(() -> new RuntimeException("副总员工不存在：" + parent.getManagerId()));
        if (manager.getUserId() == null) {
            throw new RuntimeException("副总未绑定用户：" + manager.getId());
        }
        return List.of(manager.getUserId());
    }

    private Integer parseInt(String value, String fieldName) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new RuntimeException(fieldName + " 格式错误：" + value);
        }
    }
}
