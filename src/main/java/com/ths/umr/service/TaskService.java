package com.ths.umr.service;

import com.alibaba.fastjson.JSON;
import com.ths.umr.dto.SqlBuildRequest;
import com.ths.umr.entity.AnalysisTask;
import com.ths.umr.enums.AnalysisType;
import com.ths.umr.repository.AnalysisTaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 任务管理服务
 * 处理任务的查询、删除、重跑等业务逻辑
 */
@Service
public class TaskService {

    @Autowired
    private AnalysisTaskRepository taskRepository;

    @Autowired
    private AnalysisService analysisService;

    /**
     * 分页查询任务
     */
    public Map<String, Object> findPage(int page, int size) {
        List<AnalysisTask> all = taskRepository.findAll();
        int total = all.size();
        int start = page * size;
        int end = Math.min(start + size, total);

        List<AnalysisTask> pageData = (start < total) ? all.subList(start, end) : List.of();

        Map<String, Object> result = new HashMap<>();
        result.put("content", pageData);
        result.put("page", page);
        result.put("size", size);
        result.put("total", total);
        result.put("totalPages", (int) Math.ceil((double) total / size));
        return result;
    }

    /**
     * 根据ID查询任务
     */
    public Optional<AnalysisTask> findById(Long id) {
        return taskRepository.findById(id);
    }

    /**
     * 根据状态查询任务
     */
    public List<AnalysisTask> findByStatus(String status) {
        return taskRepository.findByStatusOrderByCreatedAtDesc(status);
    }

    /**
     * 根据指标代码查询任务
     */
    public List<AnalysisTask> findByMetricCode(String metricCode) {
        return taskRepository.findByMetricCodeOrderByCreatedAtDesc(metricCode);
    }

    /**
     * 根据分析类型查询任务
     */
    public List<AnalysisTask> findByAnalysisType(String analysisType) {
        return taskRepository.findByAnalysisTypeOrderByCreatedAtDesc(analysisType);
    }

    /**
     * 查询最近N天的任务
     */
    public List<AnalysisTask> findRecent(int days) {
        LocalDateTime since = LocalDateTime.now().minusDays(days);
        return taskRepository.findRecentTasks(since);
    }

    /**
     * 查询待执行的任务
     */
    public List<AnalysisTask> findPending() {
        return taskRepository.findPendingTasks();
    }

    /**
     * 检查任务是否存在
     */
    public boolean exists(Long id) {
        return taskRepository.existsById(id);
    }

    /**
     * 删除任务
     */
    @Transactional
    public void delete(Long id) {
        if (!taskRepository.existsById(id)) {
            throw new IllegalArgumentException("任务不存在: " + id);
        }
        taskRepository.deleteById(id);
    }

    /**
     * 批量删除任务
     */
    @Transactional
    public void batchDelete(List<Long> ids) {
        taskRepository.deleteAllById(ids);
    }

    /**
     * 清空失败的任务
     */
    @Transactional
    public int clearFailed() {
        List<AnalysisTask> failed = taskRepository.findByStatusOrderByCreatedAtDesc("FAILED");
        int count = failed.size();
        taskRepository.deleteAll(failed);
        return count;
    }

    /**
     * 重跑任务
     */
    @Transactional
    public Map<String, Object> rerun(Long id) {
        AnalysisTask oldTask = taskRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("任务不存在: " + id));

        // 根据旧任务构建请求
        SqlBuildRequest request = new SqlBuildRequest();
        request.setMetricCode(oldTask.getMetricCode());
        request.setAnalysisType(AnalysisType.fromCode(oldTask.getAnalysisType()));
        request.setSources(JSON.parseArray(oldTask.getSources(), String.class));
        request.setDateRange("LATEST");
        request.setDays(10);
        request.setOnlyDiff(false);

        // 执行新任务
        Map<String, Object> result = analysisService.analyze(request);
        result.put("rerunFrom", id);

        return result;
    }

    /**
     * 获取任务统计
     */
    public Map<String, Object> getStats() {
        List<AnalysisTask> all = taskRepository.findAll();

        long total = all.size();
        long success = all.stream().filter(t -> "SUCCESS".equals(t.getStatus())).count();
        long failed = all.stream().filter(t -> "FAILED".equals(t.getStatus())).count();
        long pending = all.stream().filter(t -> "PENDING".equals(t.getStatus())).count();
        long running = all.stream().filter(t -> "RUNNING".equals(t.getStatus())).count();

        Map<String, Object> stats = new HashMap<>();
        stats.put("total", total);
        stats.put("success", success);
        stats.put("failed", failed);
        stats.put("pending", pending);
        stats.put("running", running);
        stats.put("successRate", total > 0 ? String.format("%.2f%%", success * 100.0 / total) : "0%");

        return stats;
    }
}
