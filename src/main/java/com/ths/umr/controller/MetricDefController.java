package com.ths.umr.controller;

import com.ths.umr.entity.MetricDef;
import com.ths.umr.service.MetricDefService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 指标定义管理控制器
 * 只负责接收请求、调用Service、返回响应
 */
@RestController
@RequestMapping("/api/metrics")
@CrossOrigin(origins = "*")
public class MetricDefController {

    @Autowired
    private MetricDefService metricDefService;

    /**
     * 查询所有指标
     * GET /api/metrics
     */
    @GetMapping
    public List<MetricDef> list() {
        return metricDefService.findAll();
    }

    /**
     * 查询启用的指标
     * GET /api/metrics/active
     */
    @GetMapping("/active")
    public List<MetricDef> listActive() {
        return metricDefService.findAllActive();
    }

    /**
     * 根据代码查询指标
     * GET /api/metrics/{code}
     */
    @GetMapping("/{code}")
    public ResponseEntity<?> getByCode(@PathVariable String code) {
        return metricDefService.findByCode(code)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * 根据分析类型查询指标
     * GET /api/metrics/by-type?type=ACCURACY
     */
    @GetMapping("/by-type")
    public List<MetricDef> listByType(@RequestParam("type") String analysisType) {
        return metricDefService.findByAnalysisType(analysisType);
    }

    /**
     * 新增指标
     * POST /api/metrics
     */
    @PostMapping
    public ResponseEntity<?> create(@RequestBody MetricDef metricDef) {
        try {
            MetricDef saved = metricDefService.create(metricDef);
            return ResponseEntity.ok(successResult(saved, "指标创建成功"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(errorResult(e.getMessage()));
        }
    }

    /**
     * 更新指标
     * PUT /api/metrics/{code}
     */
    @PutMapping("/{code}")
    public ResponseEntity<?> update(@PathVariable String code, @RequestBody MetricDef metricDef) {
        try {
            MetricDef saved = metricDefService.update(code, metricDef);
            return ResponseEntity.ok(successResult(saved, "指标更新成功"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 删除指标（级联删除关联的来源映射）
     * DELETE /api/metrics/{code}
     */
    @DeleteMapping("/{code}")
    public ResponseEntity<?> delete(@PathVariable String code) {
        try {
            metricDefService.delete(code);
            return ResponseEntity.ok(successMessage("指标删除成功: " + code));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 启用/停用指标
     * PATCH /api/metrics/{code}/status?enabled=true
     */
    @PatchMapping("/{code}/status")
    public ResponseEntity<?> toggleStatus(
            @PathVariable String code,
            @RequestParam("enabled") boolean enabled) {
        try {
            MetricDef metricDef = metricDefService.toggleStatus(code, enabled);
            return ResponseEntity.ok(successResult(metricDef, enabled ? "指标已启用" : "指标已停用"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ========== 私有辅助方法 ==========

    private Map<String, Object> successResult(Object data, String message) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", data);
        result.put("message", message);
        return result;
    }

    private Map<String, Object> successMessage(String message) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", message);
        return result;
    }

    private Map<String, Object> errorResult(String error) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("error", error);
        return result;
    }
}
