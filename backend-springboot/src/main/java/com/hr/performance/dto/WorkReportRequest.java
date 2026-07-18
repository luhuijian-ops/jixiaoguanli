package com.hr.performance.dto;

import lombok.Data;
import java.time.LocalDate;

/**
 * 工作汇报创建/更新请求 DTO
 */
@Data
public class WorkReportRequest {
    private Integer id;
    private Integer employeeId;
    private Integer cycleId;
    private Integer goalId;
    /** DAILY / WEEKLY */
    private String type;
    private LocalDate reportDate;
    private String content;
    private String nextPlan;
    private String problems;
    private Double hours;
    private Integer completion;
    /** 仅审阅时使用：CONFIRMED / REJECTED */
    private String reviewAction;
    private String reviewComment;
}
