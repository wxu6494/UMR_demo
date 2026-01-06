package com.ths.umr.entity;

import lombok.Data;
import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 分析任务实体
 * 记录每次分析任务的执行情况
 */
@Data
@Entity
@Table(name = "analysis_task")
public class AnalysisTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 任务名称
     */
    @Column(name = "task_name", length = 100, nullable = false)
    private String taskName;

    /**
     * 指标代码
     */
    @Column(name = "metric_code", length = 50, nullable = false)
    private String metricCode;

    /**
     * 分析类型: COMPLETENESS, TIMELINESS, ACCURACY
     */
    @Column(name = "analysis_type", length = 20, nullable = false)
    private String analysisType;

    /**
     * 参与对比的数据源，JSON数组格式
     */
    @Column(name = "sources", length = 500, nullable = false)
    private String sources;

    /**
     * 生成的SQL语句
     */
    @Column(name = "generated_sql", columnDefinition = "TEXT")
    private String generatedSql;

    /**
     * 任务状态: PENDING, RUNNING, SUCCESS, FAILED
     */
    @Column(name = "status", length = 20)
    private String status = "PENDING";

    /**
     * 结果摘要，JSON格式
     */
    @Column(name = "result_summary", columnDefinition = "TEXT")
    private String resultSummary;

    /**
     * 错误信息
     */
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    /**
     * 开始时间
     */
    @Column(name = "start_time")
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    /**
     * 标记任务开始
     */
    public void markRunning() {
        this.status = "RUNNING";
        this.startTime = LocalDateTime.now();
    }

    /**
     * 标记任务成功
     */
    public void markSuccess(String resultSummary) {
        this.status = "SUCCESS";
        this.resultSummary = resultSummary;
        this.endTime = LocalDateTime.now();
    }

    /**
     * 标记任务失败
     */
    public void markFailed(String errorMessage) {
        this.status = "FAILED";
        this.errorMessage = errorMessage;
        this.endTime = LocalDateTime.now();
    }
}
