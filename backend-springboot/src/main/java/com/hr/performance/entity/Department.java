package com.hr.performance.entity;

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

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToOne
    @JoinColumn(name = "managerId", insertable = false, updatable = false)
    private Employee manager;

    @OneToMany(mappedBy = "department")
    private List<Employee> employees;
}
