package com.hr.performance.controller;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.dto.PageResponse;
import com.hr.performance.entity.*;
import com.hr.performance.service.EmployeeService;
import com.hr.performance.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class EmployeeController {

    @Autowired private EmployeeService empService;
    @Autowired private JwtUtil jwtUtil;

    @GetMapping("/employees")
    public ResponseEntity<ApiResponse<PageResponse<Employee>>> list(
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestHeader("Authorization") String auth) {
        String role = jwtUtil.getRole(auth.substring(7));
        Integer userId = jwtUtil.getUserId(auth.substring(7));
        return ResponseEntity.ok(empService.list(departmentId, keyword, page, pageSize, userId, role));
    }

    @GetMapping("/employees/{id}")
    public ResponseEntity<ApiResponse<Employee>> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(empService.getById(id));
    }

    @PostMapping("/employees")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<Employee>> create(@RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(empService.create(body));
    }

    @PutMapping("/employees/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<Employee>> update(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(empService.update(id, body));
    }

    @DeleteMapping("/employees/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Integer id) {
        return ResponseEntity.ok(empService.delete(id));
    }

    @GetMapping("/departments")
    public ResponseEntity<ApiResponse<List<Department>>> listDepartments() {
        return ResponseEntity.ok(empService.listDepartments());
    }

    @PostMapping("/departments")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<Department>> createDepartment(@RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(empService.createDepartment(body));
    }

    @PutMapping("/departments/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<Department>> updateDepartment(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(empService.updateDepartment(id, body));
    }

    @DeleteMapping("/departments/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<Void>> deleteDepartment(@PathVariable Integer id) {
        return ResponseEntity.ok(empService.deleteDepartment(id));
    }
}
