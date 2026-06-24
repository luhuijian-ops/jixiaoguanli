package com.hr.performance.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TurnoverRiskItem {

    private Integer employeeId;
    private String employeeName;
    private String departmentName;
    private String position;
    private String riskLevel;
    private String riskReason;
    private String latestGrade;
    private Double latestScore;
    private String pipStatus;
    private LocalDateTime lastResultAt;
}
