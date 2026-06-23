package com.hr.performance.service;

import com.hr.performance.entity.*;
import com.hr.performance.repository.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ExcelExportService {

    @Autowired
    private PerformanceResultRepository resultRepo;
    @Autowired
    private EvaluationRepository evalRepo;
    @Autowired
    private PerformanceCycleRepository cycleRepo;

    public byte[] exportResults(Integer cycleId) {
        List<PerformanceResult> results = cycleId != null ? resultRepo.findByCycleId(cycleId) : resultRepo.findAll();
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("考核结果");
            createHeaderRow(sheet, new String[]{"排名", "姓名", "部门", "总分", "自评得分", "上级得分", "同事得分", "等级", "反馈"});
            int rowIdx = 1;
            for (PerformanceResult r : results) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(r.getRanking() != null ? r.getRanking() : 0);
                row.createCell(1).setCellValue(r.getEmployee() != null && r.getEmployee().getUser() != null ? r.getEmployee().getUser().getName() : "");
                row.createCell(2).setCellValue(r.getEmployee() != null && r.getEmployee().getDepartment() != null ? r.getEmployee().getDepartment().getName() : "");
                row.createCell(3).setCellValue(r.getTotalScore());
                row.createCell(4).setCellValue(r.getSelfScore() != null ? r.getSelfScore() : 0);
                row.createCell(5).setCellValue(r.getSuperiorScore() != null ? r.getSuperiorScore() : 0);
                row.createCell(6).setCellValue(r.getPeerScore() != null ? r.getPeerScore() : 0);
                row.createCell(7).setCellValue(r.getGrade());
                row.createCell(8).setCellValue(r.getFeedback() != null ? r.getFeedback() : "");
            }
            autoSizeColumns(sheet, 9);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("导出考核结果失败", e);
        }
    }

    public byte[] exportEvaluations(Integer cycleId) {
        List<Evaluation> list = cycleId != null ? evalRepo.findByCycleId(cycleId) : evalRepo.findAll();
        Map<Integer, String> cycleNameMap = new HashMap<>();
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("评价明细");
            createHeaderRow(sheet, new String[]{"考核周期", "被评价人", "评价人", "评价类型", "评分", "评语", "优势", "待改进"});
            int rowIdx = 1;
            for (Evaluation e : list) {
                String cycleName = cycleNameMap.computeIfAbsent(e.getCycleId(),
                        id -> cycleRepo.findById(id).map(PerformanceCycle::getName).orElse(""));
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(cycleName);
                row.createCell(1).setCellValue(e.getEvaluatee() != null && e.getEvaluatee().getUser() != null ? e.getEvaluatee().getUser().getName() : "");
                row.createCell(2).setCellValue(e.getEvaluator() != null ? e.getEvaluator().getName() : "");
                row.createCell(3).setCellValue(e.getType());
                row.createCell(4).setCellValue(e.getScore());
                row.createCell(5).setCellValue(e.getComment() != null ? e.getComment() : "");
                row.createCell(6).setCellValue(e.getStrengths() != null ? e.getStrengths() : "");
                row.createCell(7).setCellValue(e.getImprovements() != null ? e.getImprovements() : "");
            }
            autoSizeColumns(sheet, 8);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("导出评价明细失败", e);
        }
    }

    public byte[] exportRanking(Integer cycleId) {
        List<PerformanceResult> results = cycleId != null ? resultRepo.findByCycleId(cycleId) : resultRepo.findAll();
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("绩效排名");
            createHeaderRow(sheet, new String[]{"排名", "姓名", "部门", "总分", "等级"});
            int rowIdx = 1;
            for (PerformanceResult r : results) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(r.getRanking() != null ? r.getRanking() : 0);
                row.createCell(1).setCellValue(r.getEmployee() != null && r.getEmployee().getUser() != null ? r.getEmployee().getUser().getName() : "");
                row.createCell(2).setCellValue(r.getEmployee() != null && r.getEmployee().getDepartment() != null ? r.getEmployee().getDepartment().getName() : "");
                row.createCell(3).setCellValue(r.getTotalScore());
                row.createCell(4).setCellValue(r.getGrade());
            }
            autoSizeColumns(sheet, 5);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("导出绩效排名失败", e);
        }
    }

    private void createHeaderRow(Sheet sheet, String[] headers) {
        Row row = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(headers[i]);
            CellStyle style = sheet.getWorkbook().createCellStyle();
            Font font = sheet.getWorkbook().createFont();
            font.setBold(true);
            style.setFont(font);
            cell.setCellStyle(style);
        }
    }

    private void autoSizeColumns(Sheet sheet, int columnCount) {
        for (int i = 0; i < columnCount; i++) {
            sheet.autoSizeColumn(i);
        }
    }
}
