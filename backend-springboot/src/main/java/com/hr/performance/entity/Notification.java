package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Data
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "userId", nullable = false)
    private Integer userId;

    @Column(nullable = false, length = 50)
    private String type;

    @Column(nullable = false, length = 191)
    private String title;

    @Column(nullable = false, length = 2000)
    private String content;

    @Column(name = "isRead")
    private Boolean isRead = false;

    @Column(name = "relatedId")
    private Integer relatedId;

    @Column(name = "relatedType", length = 50)
    private String relatedType;

    @Column(name = "createdAt", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "userId", insertable = false, updatable = false)
    private User user;
}
