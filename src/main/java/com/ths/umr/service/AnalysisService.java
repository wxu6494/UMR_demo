package com.ths.umr.service;

import com.alibaba.fastjson.JSON;
import com.ths.umr.builder.SqlBuilderService;
import com.ths.umr.dto.SqlBuildRequest;
import com.ths.umr.dto.SqlBuildResult;
import com.ths.umr.entity.AnalysisTask;
import com.ths.umr.entity.MetricDef;
import com.ths.umr.enums.AnalysisType;
import com.ths.umr.repository.AnalysisTaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 分析服务
 * 提供指标分析的业务逻辑
 */
@Service
public class AnalysisService {

    private static final Logger logger = LoggerFactory.getLogger(AnalysisService.class);

    @Autowired
    private SqlBuilderService sqlBuilderService;

    @Autowired
    private AnalysisTaskRepository taskRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 创建并执行分析任务
     */
    @Transactional
    public Map<String, Object> analyze(SqlBuildRequest request) {
        Map<String, Object> response = new HashMap<>();
        
        // 1. 创建任务记录
        AnalysisTask task = new AnalysisTask();
        task.setTaskName(generateTaskName(request));
        task.setMetricCode(request.getMetricCode());
        task.setAnalysisType(request.getAnalysisType().getCode());
        task.setSources(JSON.toJSONString(request.getSources()));
        task.markRunning();
        taskRepository.save(task);

        try {
            // 2. 生成SQL
            SqlBuildResult buildResult = sqlBuilderService.build(request);
            if (!buildResult.isSuccess()) {
                task.markFailed(buildResult.getErrorMessage());
                taskRepository.save(task);
                response.put("success", false);
                response.put("error", buildResult.getErrorMessage());
                return response;
            }

            task.setGeneratedSql(buildResult.getSql());

            // 3. 执行SQL
            List<Map<String, Object>> data = jdbcTemplate.queryForList(buildResult.getSql());

            // 4. 生成结果摘要
            Map<String, Object> summary = generateSummary(request.getAnalysisType(), data);
            task.markSuccess(JSON.toJSONString(summary));
            taskRepository.save(task);

            // 5. 构建响应
            response.put("success", true);
            response.put("taskId", task.getId());
            response.put("sql", buildResult.getFormattedSql());
            response.put("data", data);
            response.put("summary", summary);
            response.put("meta", Map.of(
                    "metricCode", request.getMetricCode(),
                    "analysisType", request.getAnalysisType().getName(),
                    "sources", request.getSources(),
                    "rowCount", data.size()
            ));

        } catch (Exception e) {
            logger.error("分析执行失败", e);
            task.markFailed(e.getMessage());
            taskRepository.save(task);
            response.put("success", false);
            response.put("error", "执行失败: " + e.getMessage());
        }

        return response;
    }

    /**
     * 仅生成SQL，不执行
     */
    public SqlBuildResult generateSql(SqlBuildRequest request) {
        return sqlBuilderService.build(request);
    }

    /**
     * 获取所有指标
     */
    public List<MetricDef> getAllMetrics() {
        return sqlBuilderService.getAllMetrics();
    }

    /**
     * 获取指标支持的来源
     */
    public List<String> getMetricSources(String metricCode) {
        return sqlBuilderService.getAvailableSources(metricCode);
    }

    /**
     * 获取任务历史
     */
    public List<AnalysisTask> getTaskHistory(int limit) {
        return taskRepository.findByStatusOrderByCreatedAtDesc("SUCCESS");
    }

    /**
     * 生成任务名称
     */
    private String generateTaskName(SqlBuildRequest request) {
        return String.format("%s_%s_%d", 
                request.getMetricCode(), 
                request.getAnalysisType().getCode(),
                System.currentTimeMillis());
    }

    /**
     * 生成结果摘要
     */
    private Map<String, Object> generateSummary(AnalysisType analysisType, List<Map<String, Object>> data) {
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRows", data.size());

        switch (analysisType) {
            case ACCURACY:
                long consistentCount = data.stream()
                        .filter(row -> {
                            Object status = row.get("check_status");
                            return status != null && (Integer.parseInt(status.toString()) == 1);
                        })
                        .count();
                summary.put("consistentCount", consistentCount);
                summary.put("inconsistentCount", data.size() - consistentCount);
                summary.put("consistencyRate", data.isEmpty() ? 0 : 
                        String.format("%.2f%%", (consistentCount * 100.0 / data.size())));
                break;

            case COMPLETENESS:
                // 可以添加更多统计
                break;

            case TIMELINESS:
                // 计算平均延迟等
                break;
        }

        return summary;
    }
}
