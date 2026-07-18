package com.hr.performance.service;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.entity.*;
import com.hr.performance.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class AssessmentTemplateService {

    @Autowired private AssessmentTemplateRepository templateRepo;
    @Autowired private AssessmentTemplateItemRepository itemRepo;
    @Autowired private CycleTemplateRepository cycleTemplateRepo;
    @Autowired private PerformanceGoalRepository goalRepo;
    @Autowired private EmployeeRepository empRepo;
    @Autowired private PerformanceCycleRepository cycleRepo;

    public ApiResponse<List<AssessmentTemplate>> list(String position) {
        List<AssessmentTemplate> list = position != null ?
                templateRepo.findByApplicablePosition(position) : templateRepo.findAll();
        for (AssessmentTemplate t : list) {
            t.setItems(itemRepo.findByTemplateId(t.getId()));
        }
        return ApiResponse.ok(list);
    }

    public ApiResponse<AssessmentTemplate> getById(Integer id) {
        AssessmentTemplate t = templateRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("考核模板不存在"));
        t.setItems(itemRepo.findByTemplateId(id));
        return ApiResponse.ok(t);
    }

    @Transactional
    public ApiResponse<AssessmentTemplate> create(Map<String, Object> body, Integer userId) {
        AssessmentTemplate t = new AssessmentTemplate();
        t.setName((String) body.get("name"));
        t.setApplicablePosition((String) body.get("applicablePosition"));
        t.setDescription((String) body.get("description"));
        t.setCreatedBy(userId);
        AssessmentTemplate saved = templateRepo.save(t);

        saveItems(saved.getId(), (List<Map<String, Object>>) body.get("items"));
        saved.setItems(itemRepo.findByTemplateId(saved.getId()));
        return ApiResponse.ok(saved, "创建成功");
    }

    @Transactional
    public ApiResponse<AssessmentTemplate> update(Integer id, Map<String, Object> body) {
        AssessmentTemplate t = templateRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("考核模板不存在"));
        if (body.get("name") != null) t.setName((String) body.get("name"));
        if (body.containsKey("applicablePosition")) t.setApplicablePosition((String) body.get("applicablePosition"));
        if (body.get("description") != null) t.setDescription((String) body.get("description"));
        if (body.get("status") != null) t.setStatus((String) body.get("status"));
        AssessmentTemplate saved = templateRepo.save(t);

        if (body.containsKey("items")) {
            itemRepo.findByTemplateId(id).forEach(itemRepo::delete);
            saveItems(id, (List<Map<String, Object>>) body.get("items"));
        }
        saved.setItems(itemRepo.findByTemplateId(id));
        return ApiResponse.ok(saved, "更新成功");
    }

    private void saveItems(Integer templateId, List<Map<String, Object>> items) {
        if (items == null) return;
        for (Map<String, Object> item : items) {
            AssessmentTemplateItem i = new AssessmentTemplateItem();
            i.setTemplateId(templateId);
            i.setName((String) item.get("name"));
            i.setDescription((String) item.get("description"));
            i.setWeight(((Number) item.get("weight")).doubleValue());
            i.setUnit((String) item.get("unit"));
            i.setTargetValue((String) item.get("targetValue"));
            itemRepo.save(i);
        }
    }

    @Transactional
    public ApiResponse<Void> delete(Integer id) {
        AssessmentTemplate t = templateRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("考核模板不存在"));
        itemRepo.findByTemplateId(id).forEach(itemRepo::delete);
        templateRepo.delete(t);
        return ApiResponse.ok(null, "删除成功");
    }

    @Transactional
    public ApiResponse<Void> applyToCycle(Integer cycleId, Map<String, Integer> positionTemplateMap) {
        cycleRepo.findById(cycleId).orElseThrow(() -> new RuntimeException("考核周期不存在"));
        for (Map.Entry<String, Integer> entry : positionTemplateMap.entrySet()) {
            CycleTemplate ct = cycleTemplateRepo.findByCycleIdAndPosition(cycleId, entry.getKey())
                    .orElse(new CycleTemplate());
            ct.setCycleId(cycleId);
            ct.setPosition(entry.getKey());
            ct.setTemplateId(entry.getValue());
            cycleTemplateRepo.save(ct);
        }
        return ApiResponse.ok(null, "应用成功");
    }

    @Transactional
    public ApiResponse<Void> generateGoalsFromTemplate(Integer cycleId) {
        cycleRepo.findById(cycleId).orElseThrow(() -> new RuntimeException("考核周期不存在"));
        List<CycleTemplate> cycleTemplates = cycleTemplateRepo.findByCycleId(cycleId);
        if (cycleTemplates.isEmpty()) {
            return ApiResponse.fail("该周期尚未绑定任何模板");
        }
        int created = 0;
        for (CycleTemplate ct : cycleTemplates) {
            List<AssessmentTemplateItem> items = itemRepo.findByTemplateId(ct.getTemplateId());
            List<Employee> employees = empRepo.findByPosition(ct.getPosition());
            for (Employee emp : employees) {
                for (AssessmentTemplateItem item : items) {
                    if (goalRepo.findByCycleIdAndEmployeeIdAndTitle(cycleId, emp.getId(), item.getName()).isEmpty()) {
                        PerformanceGoal g = new PerformanceGoal();
                        g.setCycleId(cycleId);
                        g.setEmployeeId(emp.getId());
                        g.setTitle(item.getName());
                        g.setDescription(item.getDescription());
                        g.setWeight(item.getWeight() != null ? item.getWeight() : 0);
                        g.setTargetValue(item.getTargetValue());
                        g.setSource("TEMPLATE");
                        g.setTemplateItemId(item.getId());
                        goalRepo.save(g);
                        created++;
                    }
                }
            }
        }
        return ApiResponse.ok(null, "生成成功，共创建 " + created + " 个目标");
    }

    public ApiResponse<List<CycleTemplate>> listCycleTemplates(Integer cycleId) {
        return ApiResponse.ok(cycleTemplateRepo.findByCycleId(cycleId));
    }
}
