package com.ths.umr.entity;

import lombok.Data;
import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * 指标定义实体
 * 定义"我们要对比什么"
 */
@Data
@Entity
@Table(name = "metric_def")
public class MetricDef {

    /**
     * 指标代码，如: price_high, net_value
     */
    @Id
    @Column(name = "metric_code", length = 50)
    private String metricCode;

    /**
     * 指标名称
     */
    @Column(name = "metric_name", length = 100, nullable = false)
    private String metricName;

    /**
     * 指标描述
     */
    @Column(name = "metric_desc", length = 500)
    private String metricDesc;

    /**
     * 数据类型: decimal, string, integer
     */
    @Column(name = "data_type", length = 20)
    private String dataType = "decimal";

    /**
     * 对比容错阈值
     */
    @Column(name = "threshold", precision = 10, scale = 4)
    private BigDecimal threshold = new BigDecimal("0.01");

    /**
     * 支持的分析类型，逗号分隔
     */
    @Column(name = "analysis_types", length = 100)
    private String analysisTypes = "ACCURACY";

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
     * 获取支持的分析类型列表
     */
    @Transient
    public List<String> getAnalysisTypeList() {
        if (analysisTypes == null || analysisTypes.isEmpty()) {
            return Arrays.asList("ACCURACY");
        }
        return Arrays.asList(analysisTypes.split(","));
    }

    /**
     * 检查是否支持指定的分析类型
     */
    public boolean supportsAnalysisType(String type) {
        return getAnalysisTypeList().contains(type);
    }
}
