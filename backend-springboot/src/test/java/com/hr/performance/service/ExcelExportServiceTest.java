package com.hr.performance.service;

import com.hr.performance.entity.Evaluation;
import com.hr.performance.entity.PerformanceResult;
import com.hr.performance.repository.EvaluationRepository;
import com.hr.performance.repository.PerformanceResultRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExcelExportServiceTest {

    @Mock
    private PerformanceResultRepository resultRepo;

    @Mock
    private EvaluationRepository evalRepo;

    @InjectMocks
    private ExcelExportService excelExportService;

    @Test
    void exportResults_emptyList_returnsValidXlsx() {
        when(resultRepo.findAll()).thenReturn(Collections.emptyList());
        byte[] data = excelExportService.exportResults(null);
        assertNotNull(data);
        assertTrue(data.length > 0);
    }

    @Test
    void exportRanking_withResult_returnsValidXlsx() {
        PerformanceResult r = new PerformanceResult();
        r.setRanking(1);
        r.setTotalScore(88.5);
        r.setGrade("B");
        when(resultRepo.findByCycleId(1)).thenReturn(Collections.singletonList(r));
        byte[] data = excelExportService.exportRanking(1);
        assertNotNull(data);
        assertTrue(data.length > 0);
    }

    @Test
    void exportEvaluations_emptyList_returnsValidXlsx() {
        when(evalRepo.findAll()).thenReturn(Collections.emptyList());
        byte[] data = excelExportService.exportEvaluations(null);
        assertNotNull(data);
        assertTrue(data.length > 0);
    }
}
