package com.hr.performance.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 工作汇报实体（日报 / 周报）
 *
 * 状态流转：DRAFT（草稿）→ SUBMITTED（已提交）→ CONFIRMED（已确认）/ REJECTED（已退回）
 *
 * 与绩效目标、考核周期关联，评价时可作为参考。
 */
@Entity
@Table(name = "work_reports")
@Data
public class WorkReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** 员工 ID（必填） */
    @Column(name = "employee_id", nullable = false)
    private Integer employeeId;

    /** 考核周期 ID（可选，便于按周期汇总） */
    @Column(name = "cycle_id")
    private Integer cycleId;

    /** 关联目标 ID（可选，让汇报锚定到具体目标） */
    @Column(name = "goal_id")
    private Integer goalId;

    /** 汇报类型：DAILY（日报） / WEEKLY（周报） */
    @Column(nullable = false, length = 20)
    private String type = "DAILY";

    /** 汇报日期（日报为当天，周报为本周最后一天） */
    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    /** 本期完成的工作内容（最多 2000 字） */
    @Column(length = 2000)
    private String content;

    /** 下期/明日计划 */
    @Column(name = "next_plan", length = 2000)
    private String nextPlan;

    /** 遇到的问题 / 风险 */
    @Column(length = 1000)
    private String problems;

    /** 工时（小时） */
    @Column(name = "hours")
    private Double hours;

    /** 完成度（0-100） */
    @Column(name = "completion")
    private Integer completion = 0;

    /** 状态：DRAFT / SUBMITTED / CONFIRMED / REJECTED */
    @Column(nullable = false, length = 20)
    private String status = "DRAFT";

    /** 提交时间 */
    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    /** 审阅人 user_id */
    @Column(name = "reviewer_user_id")
    private Integer reviewerUserId;

    /** 审阅时间 */
    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    /** 审阅意见 */
    @Column(name = "review_comment", length = 500)
    private String reviewComment;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();
}
