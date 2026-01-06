package com.ths.umr.builder;

import com.ths.umr.entity.MetricSourceMap;

import java.util.List;
import java.util.stream.Collectors;

/**
 * SQL构建基础工具类
 * 提供各策略共用的SQL片段生成方法
 */
public abstract class BaseSqlBuilder {

    protected static final String NEWLINE = "\n";
    protected static final String INDENT = "    ";

    /**
     * 生成日期过滤条件
     */
    protected String buildDateFilter(String dateRange, Integer days, String tableName) {
        if ("LATEST".equalsIgnoreCase(dateRange)) {
            return String.format("(SELECT MAX(end_date) FROM %s WHERE end_date >= DATE_SUB(CURDATE(), INTERVAL %d DAY))",
                    tableName, days != null ? days : 10);
        } else {
            return String.format("DATE_SUB(CURDATE(), INTERVAL %d DAY)", days != null ? days : 10);
        }
    }

    /**
     * 生成来源IN条件
     */
    protected String buildSourceInClause(List<String> sources) {
        return sources.stream()
                .map(s -> "'" + s + "'")
                .collect(Collectors.joining(", "));
    }

    /**
     * 生成来源过滤条件
     */
    protected String buildSourceFilter(List<MetricSourceMap> sourceMaps) {
        return sourceMaps.stream()
                .map(m -> "'" + m.getSourceCode() + "'")
                .collect(Collectors.joining(", "));
    }

    /**
     * 生成股票代码CASE表达式
     * 用于处理不同来源的代码转换规则
     */
    protected String buildStockCodeCase(List<MetricSourceMap> sourceMaps) {
        StringBuilder sb = new StringBuilder();
        boolean hasTransform = sourceMaps.stream()
                .anyMatch(m -> m.getCodeTransform() != null && !m.getCodeTransform().isEmpty());

        if (!hasTransform) {
            return "stock_code";
        }

        sb.append("CASE");
        for (MetricSourceMap map : sourceMaps) {
            if (map.getCodeTransform() != null && !map.getCodeTransform().isEmpty()) {
                sb.append(NEWLINE).append(INDENT).append(INDENT).append(INDENT)
                        .append("WHEN source = '").append(map.getSourceCode()).append("' THEN ")
                        .append(map.getCodeTransform());
            }
        }
        sb.append(NEWLINE).append(INDENT).append(INDENT).append(INDENT)
                .append("ELSE stock_code END");

        return sb.toString();
    }

    /**
     * 生成JSON字段提取CASE表达式
     */
    protected String buildJsonExtractCase(List<MetricSourceMap> sourceMaps, String dataType) {
        StringBuilder sb = new StringBuilder();
        sb.append("CASE");

        for (MetricSourceMap map : sourceMaps) {
            String fieldPath = map.getFieldPath();
            if ("*".equals(fieldPath)) {
                continue; // 跳过整表统计类型
            }

            sb.append(NEWLINE).append(INDENT).append(INDENT).append(INDENT)
                    .append("WHEN source = '").append(map.getSourceCode()).append("' THEN ");

            // 根据数据类型选择提取方式
            if ("decimal".equalsIgnoreCase(dataType)) {
                sb.append("ROUND(CAST(JSON_UNQUOTE(JSON_EXTRACT(detail_data, '")
                        .append(fieldPath).append("')) AS DECIMAL(20, 6)), 2)");
            } else if ("integer".equalsIgnoreCase(dataType)) {
                sb.append("CAST(JSON_UNQUOTE(JSON_EXTRACT(detail_data, '")
                        .append(fieldPath).append("')) AS SIGNED)");
            } else {
                sb.append("JSON_UNQUOTE(JSON_EXTRACT(detail_data, '")
                        .append(fieldPath).append("'))");
            }
        }

        sb.append(NEWLINE).append(INDENT).append(INDENT)
                .append("END");

        return sb.toString();
    }

    /**
     * 生成时间提取CASE表达式
     */
    protected String buildTimeExtractCase(List<MetricSourceMap> sourceMaps) {
        StringBuilder sb = new StringBuilder();
        boolean hasTransform = sourceMaps.stream()
                .anyMatch(m -> m.getTimeTransform() != null && !m.getTimeTransform().isEmpty());

        if (!hasTransform) {
            return "ctime";
        }

        sb.append("CASE");
        for (MetricSourceMap map : sourceMaps) {
            if (map.getTimeTransform() != null && !map.getTimeTransform().isEmpty()) {
                sb.append(NEWLINE).append(INDENT).append(INDENT).append(INDENT)
                        .append("WHEN source = '").append(map.getSourceCode()).append("' THEN ")
                        .append(map.getTimeTransform());
            } else {
                sb.append(NEWLINE).append(INDENT).append(INDENT).append(INDENT)
                        .append("WHEN source = '").append(map.getSourceCode()).append("' THEN ctime");
            }
        }
        sb.append(NEWLINE).append(INDENT).append(INDENT)
                .append("END");

        return sb.toString();
    }

    /**
     * 格式化SQL（压缩版）
     */
    protected String compressSql(String sql) {
        return sql.replaceAll("\\s+", " ").trim();
    }
}
