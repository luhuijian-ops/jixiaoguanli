package com.hr.performance.service;

import com.hr.performance.entity.DataPermission;
import com.hr.performance.entity.Employee;
import com.hr.performance.repository.DataPermissionRepository;
import com.hr.performance.repository.EmployeeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

@Service
public class PermissionService {

    @Autowired private EmployeeRepository empRepo;
    @Autowired private DataPermissionRepository dataPermRepo;

    public enum DataScope { ALL, DEPARTMENT, SUBORDINATES, SELF }

    public DataScope getDataScope(String role, Integer userId) {
        if ("ADMIN".equals(role) || "HR".equals(role)) {
            return DataScope.ALL;
        }
        Optional<DataPermission> override = dataPermRepo.findByUserId(userId);
        if (override.isPresent()) {
            return parseScope(override.get().getScope());
        }
        Employee emp = empRepo.findByUserId(userId).orElse(null);
        if (emp == null) {
            return DataScope.SELF;
        }
        if ("MANAGER".equals(role)) {
            return emp.getManagedDepartment() != null ? DataScope.DEPARTMENT : DataScope.SUBORDINATES;
        }
        return DataScope.SELF;
    }

    private DataScope parseScope(String scope) {
        return switch (scope) {
            case "DEPARTMENT" -> DataScope.DEPARTMENT;
            case "SUBORDINATES" -> DataScope.SUBORDINATES;
            default -> DataScope.SELF;
        };
    }

    public boolean canViewEmployee(Integer viewerUserId, String role, Integer targetEmployeeId) {
        DataScope scope = getDataScope(role, viewerUserId);
        if (scope == DataScope.ALL) return true;
        if (viewerUserId == null || targetEmployeeId == null) return false;

        Employee viewer = empRepo.findByUserId(viewerUserId).orElse(null);
        Employee target = empRepo.findById(targetEmployeeId).orElse(null);
        if (viewer == null || target == null) return false;

        return switch (scope) {
            case SELF -> viewer.getId().equals(target.getId());
            case SUBORDINATES -> viewer.getId().equals(target.getId())
                    || viewer.getId().equals(target.getManagerId());
            case DEPARTMENT -> {
                Integer deptId = viewer.getDepartmentId();
                yield deptId != null && deptId.equals(target.getDepartmentId());
            }
            default -> false;
        };
    }

    public Set<Integer> getAccessibleEmployeeIds(Integer userId, String role) {
        DataScope scope = getDataScope(role, userId);
        if (scope == DataScope.ALL) {
            return Collections.emptySet();
        }
        Employee emp = empRepo.findByUserId(userId).orElse(null);
        if (emp == null) {
            return Collections.emptySet();
        }
        Set<Integer> ids = new HashSet<>();
        ids.add(emp.getId());
        if (scope == DataScope.SUBORDINATES) {
            empRepo.findByManagerId(emp.getId()).forEach(e -> ids.add(e.getId()));
        } else if (scope == DataScope.DEPARTMENT && emp.getDepartmentId() != null) {
            empRepo.findByDepartmentId(emp.getDepartmentId()).forEach(e -> ids.add(e.getId()));
        }
        return ids;
    }

    public Specification<Employee> employeeSpec(Integer userId, String role) {
        DataScope scope = getDataScope(role, userId);
        if (scope == DataScope.ALL) {
            return (root, query, cb) -> cb.conjunction();
        }
        Set<Integer> ids = getAccessibleEmployeeIds(userId, role);
        if (ids.isEmpty()) {
            return (root, query, cb) -> cb.disjunction();
        }
        return (root, query, cb) -> root.get("id").in(ids);
    }
}
