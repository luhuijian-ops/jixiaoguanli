package com.hr.performance.service.workflow;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;

public final class WorkflowContextUtil {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private WorkflowContextUtil() {
    }

    public static String toJson(Map<String, Object> context) {
        if (context == null) {
            return null;
        }
        try {
            return MAPPER.writeValueAsString(context);
        } catch (Exception e) {
            throw new RuntimeException("流程上下文序列化失败", e);
        }
    }

    public static Map<String, Object> fromJson(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return MAPPER.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new RuntimeException("流程上下文反序列化失败", e);
        }
    }
}
