package com.hr.performance.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AuditLogQuery {
    private Integer userId;
    private String action;
    private String entityType;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
}
