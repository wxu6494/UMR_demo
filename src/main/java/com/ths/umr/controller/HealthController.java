package com.ths.umr.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 健康检查控制器
 */
@RestController
public class HealthController {

    @GetMapping("/")
    public Map<String, Object> index() {
        Map<String, Object> info = new HashMap<>();
        info.put("name", "Metric Routing System");
        info.put("version", "1.0.0");
        info.put("description", "基于指标路由的动态竞品对比系统");
        info.put("status", "running");
        
        Map<String, String> endpoints = new HashMap<>();
        endpoints.put("获取所有指标", "GET /api/analysis/metrics");
        endpoints.put("获取分析类型", "GET /api/analysis/types");
        endpoints.put("生成SQL", "POST /api/analysis/generate-sql");
        endpoints.put("执行分析", "POST /api/analysis/execute");
        endpoints.put("准确性快捷分析", "GET /api/analysis/accuracy?metric={code}&sources={s1,s2}");
        endpoints.put("全面性快捷分析", "GET /api/analysis/completeness?metric={code}&sources={s1,s2}");
        endpoints.put("时效性快捷分析", "GET /api/analysis/timeliness?metric={code}&sources={s1,s2}");
        
        info.put("endpoints", endpoints);
        return info;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        Map<String, String> health = new HashMap<>();
        health.put("status", "UP");
        return health;
    }
}
