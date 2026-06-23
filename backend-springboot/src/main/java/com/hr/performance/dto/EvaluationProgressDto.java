package com.hr.performance.dto;

import lombok.Data;
import java.util.Map;

@Data
public class EvaluationProgressDto {
    private Integer employeeId;
    private String employeeName;
    private String departmentName;
    private Integer cycleId;
    private String cycleName;
    private Map<String, Boolean> completedByType;
    private double completionRate;
    private boolean overallCompleted;
}
