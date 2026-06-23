package com.hr.performance.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PerformanceHistoryItem {

    private Integer cycleId;
    private String cycleName;
    private Double totalScore;
    private String grade;
    private Integer ranking;
    private LocalDateTime createdAt;
}
