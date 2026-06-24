package com.hr.performance.service;

import com.hr.performance.dto.TalentGridItem;
import com.hr.performance.dto.TurnoverRiskItem;
import com.hr.performance.entity.*;
import com.hr.performance.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PerformanceServiceBatch3Test {

    @Mock private PerformanceCycleRepository cycleRepo;
    @Mock private PerformanceGoalRepository goalRepo;
    @Mock private EvaluationRepository evalRepo;
    @Mock private PerformanceResultRepository resultRepo;
    @Mock private EmployeeRepository empRepo;
    @Mock private EvaluationMatrixRepository matrixRepo;
    @Mock private GradeDistributionRuleRepository ruleRepo;
    @Mock private UserRepository userRepo;
    @Mock private ExtensionService extensionService;
    @Mock private AuditLogService auditLogService;
    @Mock private ImprovementPlanRepository improvementPlanRepo;
    @Mock private PermissionService permissionService;

    @InjectMocks
    private PerformanceService performanceService;

    @BeforeEach
    void setUp() {
        lenient().when(permissionService.getDataScope(anyString(), anyInt())).thenReturn(PermissionService.DataScope.ALL);
        lenient().when(permissionService.getAccessibleEmployeeIds(anyInt(), anyString())).thenReturn(Collections.emptySet());
    }

    @Test
    void getTalentGrid_classifiesEmployeeByPerformanceAndPotential() {
        Employee emp = employee(1, "张三", 80.0);
        PerformanceResult result = result(1, 85.0, "B");
        result.setCycle(cycle("2024Q1", LocalDateTime.now().minusDays(30)));
        when(empRepo.findAll()).thenReturn(List.of(emp));
        when(resultRepo.findByEmployeeId(1)).thenReturn(List.of(result));

        List<TalentGridItem> items = performanceService.getTalentGrid(null, 1, "ADMIN").getData();

        assertEquals(1, items.size());
        TalentGridItem item = items.get(0);
        assertEquals("张三", item.getEmployeeName());
        assertEquals(85.0, item.getPerformanceScore());
        assertEquals(80.0, item.getPotentialScore());
        assertEquals("HIGH", item.getPerformanceLevel());
        assertEquals("HIGH", item.getPotentialLevel());
        assertEquals("明星员工", item.getGridLabel());
    }

    @Test
    void getTalentGrid_usesDefaultPotential_whenEmployeePotentialScoreIsNull() {
        Employee emp = employee(1, "李四", null);
        PerformanceResult result = result(1, 70.0, "C");
        result.setCycle(cycle("2024Q1", LocalDateTime.now().minusDays(30)));
        when(empRepo.findAll()).thenReturn(List.of(emp));
        when(resultRepo.findByEmployeeId(1)).thenReturn(List.of(result));

        List<TalentGridItem> items = performanceService.getTalentGrid(null, 1, "ADMIN").getData();

        assertEquals(1, items.size());
        assertEquals(50.0, items.get(0).getPotentialScore());
        assertEquals("MEDIUM", items.get(0).getPerformanceLevel());
        assertEquals("LOW", items.get(0).getPotentialLevel());
    }

    @Test
    void getTurnoverRisks_flagsHighRisk_forTwoConsecutiveLowGrades() {
        Employee emp = employee(1, "王五", null);
        PerformanceResult r1 = result(1, 55.0, "D");
        PerformanceResult r2 = result(1, 50.0, "E");
        r1.setCycle(cycle("2024Q1", LocalDateTime.now().minusDays(60)));
        r2.setCycle(cycle("2024Q2", LocalDateTime.now().minusDays(30)));
        when(empRepo.findAll()).thenReturn(List.of(emp));
        when(resultRepo.findByEmployeeId(1)).thenReturn(List.of(r1, r2));
        when(improvementPlanRepo.findByEmployeeId(1)).thenReturn(List.of());

        List<TurnoverRiskItem> risks = performanceService.getTurnoverRisks(null, 1, "ADMIN").getData();

        assertEquals(1, risks.size());
        TurnoverRiskItem risk = risks.get(0);
        assertEquals("HIGH", risk.getRiskLevel());
        assertTrue(risk.getRiskReason().contains("连续"));
        assertEquals("E", risk.getLatestGrade());
    }

    @Test
    void getTurnoverRisks_escalatesToHigh_whenPipIsAtRisk() {
        Employee emp = employee(1, "赵六", null);
        PerformanceResult result = result(1, 55.0, "D");
        result.setCycle(cycle("2024Q2", LocalDateTime.now().minusDays(30)));
        ImprovementPlan plan = new ImprovementPlan();
        plan.setStatus("AT_RISK");
        plan.setCreatedAt(LocalDateTime.now());
        when(empRepo.findAll()).thenReturn(List.of(emp));
        when(resultRepo.findByEmployeeId(1)).thenReturn(List.of(result));
        when(improvementPlanRepo.findByEmployeeId(1)).thenReturn(List.of(plan));

        List<TurnoverRiskItem> risks = performanceService.getTurnoverRisks(null, 1, "ADMIN").getData();

        assertEquals(1, risks.size());
        assertEquals("HIGH", risks.get(0).getRiskLevel());
    }

    @Test
    void getPersonalTrendAnalysis_returnsTrendWithDirection() {
        Employee emp = employee(1, "孙七", null);
        PerformanceResult r1 = result(1, 75.0, "C");
        PerformanceResult r2 = result(1, 85.0, "B");
        r1.setCycle(cycle("2024Q1", LocalDateTime.now().minusDays(60)));
        r2.setCycle(cycle("2024Q2", LocalDateTime.now().minusDays(30)));
        when(empRepo.findById(1)).thenReturn(Optional.of(emp));
        when(resultRepo.findByEmployeeId(1)).thenReturn(List.of(r1, r2));

        Map<String, Object> analysis = performanceService.getPersonalTrendAnalysis(1).getData();

        assertEquals("孙七", analysis.get("employeeName"));
        assertEquals(2, analysis.get("totalCycles"));
        assertEquals(80.0, analysis.get("averageScore"));
        assertEquals("B", analysis.get("latestGrade"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> points = (List<Map<String, Object>>) analysis.get("points");
        assertEquals(2, points.size());
        assertEquals("INITIAL", points.get(0).get("trend"));
        assertEquals("UP", points.get(1).get("trend"));
    }

    private Employee employee(Integer id, String name, Double potentialScore) {
        Employee emp = new Employee();
        emp.setId(id);
        User user = new User();
        user.setName(name);
        emp.setUser(user);
        emp.setPotentialScore(potentialScore);
        return emp;
    }

    private PerformanceResult result(Integer employeeId, Double score, String grade) {
        PerformanceResult r = new PerformanceResult();
        r.setEmployeeId(employeeId);
        r.setTotalScore(score);
        r.setGrade(grade);
        r.setCreatedAt(LocalDateTime.now());
        return r;
    }

    private PerformanceCycle cycle(String name, LocalDateTime startDate) {
        PerformanceCycle c = new PerformanceCycle();
        c.setName(name);
        c.setStartDate(startDate);
        return c;
    }
}
