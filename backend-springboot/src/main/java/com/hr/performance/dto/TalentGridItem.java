package com.hr.performance.dto;

import lombok.Data;

@Data
public class TalentGridItem {

    private Integer employeeId;
    private String employeeName;
    private String departmentName;
    private String position;
    private Double performanceScore;
    private Double potentialScore;
    private String performanceLevel;
    private String potentialLevel;
    private String gridLabel;
}
