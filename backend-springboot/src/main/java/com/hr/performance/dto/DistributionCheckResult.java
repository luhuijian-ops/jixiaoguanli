package com.hr.performance.dto;

import lombok.Data;

@Data
public class DistributionCheckResult {
    private String grade;
    private int actualCount;
    private double actualPercent;
    private Double expectedMax;
    private Double expectedMin;
    private boolean violation;
    private String message;
}
