package com.hr.performance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "departments")
@Data
public class Department {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(unique = true, nullable = false, length = 191)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "managerId")
    private Integer managerId;

    @Column(name = "parentId")
    private Integer parentId;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToOne
    @JoinColumn(name = "managerId", insertable = false, updatable = false)
    @JsonIgnoreProperties({"department", "managedDepartment", "subordinates", "manager", "goals", "evaluations", "results"})
    private Employee manager;

    @ManyToOne
    @JoinColumn(name = "parentId", insertable = false, updatable = false)
    @JsonIgnoreProperties({"employees", "manager", "parent", "children"})
    private Department parent;

    @OneToMany(mappedBy = "parent")
    @JsonIgnore
    private List<Department> children;

    @OneToMany(mappedBy = "department")
    @JsonIgnore
    private List<Employee> employees;
}
