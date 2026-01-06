package com.ths.umr.controller;

import com.ths.umr.entity.MetricSourceMap;
import com.ths.umr.service.MetricSourceMapService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 指标来源映射管理控制器
 * 只负责接收请求、调用Service、返回响应
 */
@RestController
@RequestMapping("/api/source-maps")
@CrossOrigin(origins = "*")
public class MetricSourceMapController {

    @Autowired
    private MetricSourceMapService sourceMapService;

    /**
     * 查询所有映射
     * GET /api/source-maps
     */
    @GetMapping
    public List<MetricSourceMap> list() {
        return sourceMapService.findAll();
    }

    /**
     * 根据ID查询映射
     * GET /api/source-maps/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        return sourceMapService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * 根据指标代码查询映射
     * GET /api/source-maps/by-metric?code=price_high
     */
    @GetMapping("/by-metric")
    public List<MetricSourceMap> listByMetric(@RequestParam("code") String metricCode) {
        return sourceMapService.findByMetricCode(metricCode);
    }

    /**
     * 根据来源代码查询映射
     * GET /api/source-maps/by-source?code=nasdaq
     */
    @GetMapping("/by-source")
    public List<MetricSourceMap> listBySource(@RequestParam("code") String sourceCode) {
        return sourceMapService.findBySourceCode(sourceCode);
    }

    /**
     * 获取所有不重复的来源代码列表
     * GET /api/source-maps/sources
     */
    @GetMapping("/sources")
    public List<String> listAllSources() {
        return sourceMapService.findAllDistinctSourceCodes();
    }

    /**
     * 新增映射
     * POST /api/source-maps
     */
    @PostMapping
    public ResponseEntity<?> create(@RequestBody MetricSourceMap sourceMap) {
        try {
            MetricSourceMap saved = sourceMapService.create(sourceMap);
            return ResponseEntity.ok(successResult(saved, "映射创建成功"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(errorResult(e.getMessage()));
        }
    }

    /**
     * 批量新增映射
     * POST /api/source-maps/batch
     */
    @PostMapping("/batch")
    public ResponseEntity<?> batchCreate(@RequestBody List<MetricSourceMap> sourceMaps) {
        List<MetricSourceMap> saved = sourceMapService.batchCreate(sourceMaps);
        return ResponseEntity.ok(successResult(saved, "批量创建成功，共 " + saved.size() + " 条"));
    }

    /**
     * 更新映射
     * PUT /api/source-maps/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Integer id, @RequestBody MetricSourceMap sourceMap) {
        try {
            MetricSourceMap saved = sourceMapService.update(id, sourceMap);
            return ResponseEntity.ok(successResult(saved, "映射更新成功"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 删除映射
     * DELETE /api/source-maps/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        try {
            sourceMapService.delete(id);
            return ResponseEntity.ok(successMessage("映射删除成功: " + id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 启用/停用映射
     * PATCH /api/source-maps/{id}/status?enabled=true
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<?> toggleStatus(
            @PathVariable Integer id,
            @RequestParam("enabled") boolean enabled) {
        try {
            MetricSourceMap sourceMap = sourceMapService.toggleStatus(id, enabled);
            return ResponseEntity.ok(successResult(sourceMap, enabled ? "映射已启用" : "映射已停用"));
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
