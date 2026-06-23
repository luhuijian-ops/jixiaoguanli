package com.hr.performance.dto;

import lombok.Data;

import java.util.List;

@Data
public class PerformanceArchiveDto {

    private Integer employeeId;
    private String employeeName;
    private String departmentName;
    private String position;
    private String level;
    private List<PerformanceHistoryItem> history;
}
