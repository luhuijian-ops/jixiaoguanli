package com.hr.performance.service;

import com.hr.performance.entity.*;
import com.hr.performance.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExtensionServiceBatch2Test {

    @Mock private PerformanceResultRepository resultRepo;
    @Mock private PerformanceInterviewRepository interviewRepo;
    @Mock private ImprovementPlanRepository improvementPlanRepo;
    @Mock private ImprovementPlanMilestoneRepository milestoneRepo;
    @Mock private PerformanceCycleRepository cycleRepo;
    @Mock private PerformanceGoalRepository goalRepo;
    @Mock private EvaluationMatrixRepository matrixRepo;
    @Mock private AppealRepository appealRepo;
    @Mock private NotificationRepository notificationRepo;
    @Mock private KpiTemplateRepository kpiTemplateRepo;
    @Mock private GoalChangeRequestRepository changeRequestRepo;
    @Mock private EmployeeRepository empRepo;
    @Mock private AuditLogService auditLogService;

    @InjectMocks
    private ExtensionService extensionService;

    @Test
    void createInterview_savesInterviewWithResultInfo() {
        PerformanceResult result = new PerformanceResult();
        result.setId(1);
        result.setEmployeeId(2);
        result.setCycleId(3);
        when(resultRepo.findById(1)).thenReturn(Optional.of(result));
        when(interviewRepo.save(any(PerformanceInterview.class))).thenAnswer(i -> i.getArgument(0));

        extensionService.createInterview(Map.of(
                "resultId", 1,
                "interviewTime", "2024-06-01T10:00:00",
                "location", "会议室A",
                "content", "面谈内容",
                "improvements", "改进建议"
        ), 10);

        ArgumentCaptor<PerformanceInterview> captor = ArgumentCaptor.forClass(PerformanceInterview.class);
        verify(interviewRepo).save(captor.capture());
        PerformanceInterview saved = captor.getValue();
        assertEquals(Integer.valueOf(1), saved.getResultId());
        assertEquals(Integer.valueOf(2), saved.getEmployeeId());
        assertEquals(Integer.valueOf(3), saved.getCycleId());
        assertEquals(Integer.valueOf(10), saved.getInterviewerId());
        assertEquals("PLANNED", saved.getStatus());
    }

    @Test
    void signInterview_savesSignatureAndStatus() {
        PerformanceInterview interview = new PerformanceInterview();
        interview.setId(1);
        interview.setEmployeeId(5);
        when(interviewRepo.findById(1)).thenReturn(Optional.of(interview));
        when(interviewRepo.save(any(PerformanceInterview.class))).thenAnswer(i -> i.getArgument(0));

        extensionService.signInterview(1, 5, "张三");

        assertEquals("张三", interview.getEmployeeSignature());
        assertEquals("SIGNED", interview.getStatus());
        assertNotNull(interview.getSignatureTime());
    }

    @Test
    void createImprovementPlan_savesPlanWithResultInfo() {
        PerformanceResult result = new PerformanceResult();
        result.setId(1);
        result.setEmployeeId(2);
        result.setCycleId(3);
        when(resultRepo.findById(1)).thenReturn(Optional.of(result));
        when(improvementPlanRepo.save(any(ImprovementPlan.class))).thenAnswer(i -> i.getArgument(0));

        extensionService.createImprovementPlan(Map.of(
                "resultId", 1,
                "startDate", "2024-06-01T00:00:00",
                "endDate", "2024-08-01T00:00:00",
                "goalDescription", "提升代码质量"
        ), 10);

        ArgumentCaptor<ImprovementPlan> captor = ArgumentCaptor.forClass(ImprovementPlan.class);
        verify(improvementPlanRepo).save(captor.capture());
        ImprovementPlan saved = captor.getValue();
        assertEquals(Integer.valueOf(1), saved.getResultId());
        assertEquals(Integer.valueOf(2), saved.getEmployeeId());
        assertEquals(Integer.valueOf(3), saved.getCycleId());
        assertEquals(Integer.valueOf(10), saved.getManagerId());
        assertEquals("IN_PROGRESS", saved.getStatus());
    }

    @Test
    void updateMilestone_completed_setsCompletedAt() {
        ImprovementPlanMilestone milestone = new ImprovementPlanMilestone();
        milestone.setId(1);
        milestone.setPlanId(2);
        milestone.setStatus("PENDING");
        when(milestoneRepo.findById(1)).thenReturn(Optional.of(milestone));
        when(milestoneRepo.save(any(ImprovementPlanMilestone.class))).thenAnswer(i -> i.getArgument(0));

        extensionService.updateMilestone(1, Map.of("status", "COMPLETED", "comment", "已完成"));

        assertEquals("COMPLETED", milestone.getStatus());
        assertNotNull(milestone.getCompletedAt());
        assertEquals("已完成", milestone.getComment());
    }
}
