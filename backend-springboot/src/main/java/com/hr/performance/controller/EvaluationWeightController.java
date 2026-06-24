package com.hr.performance.controller;

import com.hr.performance.dto.ApiResponse;
import com.hr.performance.entity.EvaluationWeightConfig;
import com.hr.performance.repository.EvaluationWeightConfigRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name = "评价权重", description = "评价权重配置")
public class EvaluationWeightController {

    @Autowired private EvaluationWeightConfigRepository weightConfigRepo;

    @GetMapping("/evaluation-weights")
    @Operation(summary = "获取权重配置")
    public ResponseEntity<ApiResponse<EvaluationWeightConfig>> getWeights(
            @RequestParam(required = false) Integer cycleId) {
        EvaluationWeightConfig config = weightConfigRepo.findByCycleId(cycleId)
                .orElseGet(() -> weightConfigRepo.findByCycleIdIsNull().orElse(new EvaluationWeightConfig()));
        return ResponseEntity.ok(ApiResponse.ok(config));
    }

    @PostMapping("/evaluation-weights")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    @Operation(summary = "保存权重配置")
    public ResponseEntity<ApiResponse<EvaluationWeightConfig>> saveWeights(
            @RequestBody Map<String, Object> body) {
        Integer cycleId = body.get("cycleId") != null ? ((Number) body.get("cycleId")).intValue() : null;
        EvaluationWeightConfig config = weightConfigRepo.findByCycleId(cycleId)
                .orElse(new EvaluationWeightConfig());
        config.setCycleId(cycleId);
        if (body.get("selfGoalWeight") != null) config.setSelfGoalWeight(((Number) body.get("selfGoalWeight")).doubleValue());
        if (body.get("superiorGoalWeight") != null) config.setSuperiorGoalWeight(((Number) body.get("superiorGoalWeight")).doubleValue());
        if (body.get("selfEvalWeight") != null) config.setSelfEvalWeight(((Number) body.get("selfEvalWeight")).doubleValue());
        if (body.get("superiorEvalWeight") != null) config.setSuperiorEvalWeight(((Number) body.get("superiorEvalWeight")).doubleValue());
        if (body.get("peerEvalWeight") != null) config.setPeerEvalWeight(((Number) body.get("peerEvalWeight")).doubleValue());
        if (body.get("subordinateEvalWeight") != null) config.setSubordinateEvalWeight(((Number) body.get("subordinateEvalWeight")).doubleValue());

        if (!config.isValid()) {
            return ResponseEntity.ok(ApiResponse.fail("权重总和必须等于 1.0"));
        }
        return ResponseEntity.ok(ApiResponse.ok(weightConfigRepo.save(config), "保存成功"));
    }
}
