package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Data
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(unique = true, nullable = false, length = 191)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 191)
    private String name;

    @Column(nullable = false, length = 20)
    private String role = "EMPLOYEE";

    @Column(length = 500)
    private String avatar;

    @Column(name = "isActive")
    private Boolean isActive = true;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL)
    private Employee employee;

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
