package com.ths.umr.entity;

import lombok.Data;
import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 指标来源映射实体
 * 定义"数据去哪里找"，这是路由的核心
 */
@Data
@Entity
@Table(name = "metric_source_map", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"metric_code", "source_code"}))
public class MetricSourceMap {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /**
     * 关联指标代码
     */
    @Column(name = "metric_code", length = 50, nullable = false)
    private String metricCode;

    /**
     * 数据来源代码，如: nasdaq, ths, eastmoney
     */
    @Column(name = "source_code", length = 50, nullable = false)
    private String sourceCode;

    /**
     * 数据来源名称
     */
    @Column(name = "source_name", length = 100)
    private String sourceName;

    /**
     * 物理表名，如: quote, longhu
     */
    @Column(name = "table_name", length = 50, nullable = false)
    private String tableName;

    /**
     * JSON路径，如: $.high
     * 特殊值 "*" 表示整表统计
     */
    @Column(name = "field_path", length = 100, nullable = false)
    private String fieldPath;

    /**
     * 股票代码转换规则
     * 如: REPLACE(stock_code, "/", ".")
     */
    @Column(name = "code_transform", length = 200)
    private String codeTransform;

    /**
     * 时间字段转换规则
     * 如: CONVERT_TZ(ctime, "+00:00", "+08:00")
     */
    @Column(name = "time_transform", length = 200)
    private String timeTransform;

    /**
     * 额外过滤条件
     */
    @Column(name = "filter_condition", length = 500)
    private String filterCondition;

    /**
     * 优先级，数值越大优先级越高
     */
    @Column(name = "priority")
    private Integer priority = 0;

    /**
     * 状态: 0-停用, 1-启用
     */
    @Column(name = "status")
    private Integer status = 1;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * 判断是否为整表统计类型
     */
    @Transient
    public boolean isWholeTaleStat() {
        return "*".equals(fieldPath);
    }

    /**
     * 获取用于SQL的股票代码表达式
     */
    @Transient
    public String getStockCodeExpression() {
        if (codeTransform != null && !codeTransform.isEmpty()) {
            return codeTransform;
        }
        return "stock_code";
    }

    /**
     * 获取用于SQL的时间表达式
     */
    @Transient
    public String getTimeExpression() {
        if (timeTransform != null && !timeTransform.isEmpty()) {
            return timeTransform;
        }
        return "ctime";
    }
}
