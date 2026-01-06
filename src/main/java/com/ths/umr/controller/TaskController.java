package com.ths.umr.controller;

import com.ths.umr.entity.AnalysisTask;
import com.ths.umr.service.TaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 分析任务管理控制器
 * 只负责接收请求、调用Service、返回响应
 */
@RestController
@RequestMapping("/api/tasks")
@CrossOrigin(origins = "*")
public class TaskController {

    @Autowired
    private TaskService taskService;

    /**
     * 查询所有任务（分页）
     * GET /api/tasks?page=0&size=20
     */
    @GetMapping
    public Map<String, Object> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return taskService.findPage(page, size);
    }

    /**
     * 根据ID查询任务
     * GET /api/tasks/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id) {
        return taskService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * 根据状态查询任务
     * GET /api/tasks/by-status?status=SUCCESS
     */
    @GetMapping("/by-status")
    public List<AnalysisTask> listByStatus(@RequestParam String status) {
        return taskService.findByStatus(status);
    }

    /**
     * 根据指标代码查询任务
     * GET /api/tasks/by-metric?code=price_high
     */
    @GetMapping("/by-metric")
    public List<AnalysisTask> listByMetric(@RequestParam("code") String metricCode) {
        return taskService.findByMetricCode(metricCode);
    }

    /**
     * 根据分析类型查询任务
     * GET /api/tasks/by-type?type=ACCURACY
     */
    @GetMapping("/by-type")
    public List<AnalysisTask> listByType(@RequestParam("type") String analysisType) {
        return taskService.findByAnalysisType(analysisType);
    }

    /**
     * 查询最近N天的任务
     * GET /api/tasks/recent?days=7
     */
    @GetMapping("/recent")
    public List<AnalysisTask> listRecent(@RequestParam(defaultValue = "7") int days) {
        return taskService.findRecent(days);
    }

    /**
     * 查询待执行的任务
     * GET /api/tasks/pending
     */
    @GetMapping("/pending")
    public List<AnalysisTask> listPending() {
        return taskService.findPending();
    }

    /**
     * 获取任务统计
     * GET /api/tasks/stats
     */
    @GetMapping("/stats")
    public Map<String, Object> getStats() {
        return taskService.getStats();
    }

    /**
     * 删除任务
     * DELETE /api/tasks/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        try {
            taskService.delete(id);
            return ResponseEntity.ok(successMessage("任务删除成功: " + id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 批量删除任务
     * DELETE /api/tasks/batch
     */
    @DeleteMapping("/batch")
    public ResponseEntity<?> batchDelete(@RequestBody List<Long> ids) {
        taskService.batchDelete(ids);
        return ResponseEntity.ok(successMessage("批量删除成功，共 " + ids.size() + " 条"));
    }

    /**
     * 清空失败的任务
     * DELETE /api/tasks/clear-failed
     */
    @DeleteMapping("/clear-failed")
    public ResponseEntity<?> clearFailed() {
        int count = taskService.clearFailed();
        return ResponseEntity.ok(successMessage("清除失败任务成功，共 " + count + " 条"));
    }

    /**
     * 重跑任务
     * POST /api/tasks/{id}/rerun
     */
    @PostMapping("/{id}/rerun")
    public ResponseEntity<?> rerun(@PathVariable Long id) {
        try {
            Map<String, Object> result = taskService.rerun(id);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ========== 私有辅助方法 ==========

    private Map<String, Object> successMessage(String message) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", message);
        return result;
    }
}
