package com.hr.performance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "employees")
@Data
public class Employee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "userId", unique = true, nullable = false)
    private Integer userId;

    @Column(name = "employeeNo", unique = true, nullable = false, length = 191)
    private String employeeNo;

    @Column(name = "departmentId")
    private Integer departmentId;

    @Column(nullable = false)
    private String position;

    @Column(nullable = false, length = 20)
    private String level;

    @Column(name = "entryDate", nullable = false)
    private LocalDateTime entryDate;

    @Column(length = 50)
    private String phone;

    @Column(name = "managerId")
    private Integer managerId;

    @Column(name = "potentialScore")
    private Double potentialScore;

    @OneToOne
    @JoinColumn(name = "userId", insertable = false, updatable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "departmentId", insertable = false, updatable = false)
    @JsonIgnoreProperties({"employees", "manager"})
    private Department department;

    @ManyToOne
    @JoinColumn(name = "managerId", insertable = false, updatable = false)
    @JsonIgnoreProperties({"manager", "department", "managedDepartment", "subordinates", "goals", "evaluations", "results"})
    private Employee manager;

    @OneToMany(mappedBy = "manager")
    @JsonIgnore
    private List<Employee> subordinates;

    @OneToOne(mappedBy = "manager")
    @JsonIgnore
    private Department managedDepartment;

    @OneToMany(mappedBy = "employee")
    @JsonIgnore
    private List<PerformanceGoal> goals;

    @OneToMany(mappedBy = "evaluatee")
    @JsonIgnore
    private List<Evaluation> evaluations;

    @OneToMany(mappedBy = "employee")
    @JsonIgnore
    private List<PerformanceResult> results;
}
