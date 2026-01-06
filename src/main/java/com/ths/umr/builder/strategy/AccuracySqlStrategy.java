package com.ths.umr.builder.strategy;

import com.ths.umr.builder.BaseSqlBuilder;
import com.ths.umr.builder.SqlBuildStrategy;
import com.ths.umr.dto.SqlBuildRequest;
import com.ths.umr.dto.SqlBuildResult;
import com.ths.umr.entity.MetricDef;
import com.ths.umr.entity.MetricSourceMap;
import com.ths.umr.enums.AnalysisType;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 准确性分析SQL构建策略
 * 
 * 对应原SQL模板: quote_high_compare, longhu_diff
 * 核心逻辑: ABS(val1 - val2) <= threshold
 */
@Component
public class AccuracySqlStrategy extends BaseSqlBuilder implements SqlBuildStrategy {

    @Override
    public AnalysisType getSupportedType() {
        return AnalysisType.ACCURACY;
    }

    @Override
    public SqlBuildResult build(SqlBuildRequest request, MetricDef metricDef, List<MetricSourceMap> sourceMaps) {
        if (sourceMaps.isEmpty()) {
            return SqlBuildResult.fail("没有找到指标的来源映射配置");
        }

        String tableName = sourceMaps.get(0).getTableName();
        String threshold = metricDef.getThreshold().toString();
        List<String> sources = request.getSources();

        StringBuilder sql = new StringBuilder();

        // 1. 外层查询
        sql.append("SELECT * FROM (").append(NEWLINE);

        // 2. 中层聚合
        sql.append(INDENT).append("SELECT").append(NEWLINE);
        sql.append(INDENT).append(INDENT).append("r.stock_code,").append(NEWLINE);
        sql.append(INDENT).append(INDENT).append("r.end_date,").append(NEWLINE);

        // 2.1 生成每个来源的值列 MAX(CASE WHEN...)
        for (int i = 0; i < sources.size(); i++) {
            String source = sources.get(i);
            sql.append(INDENT).append(INDENT)
                    .append("MAX(CASE WHEN r.source = '").append(source)
                    .append("' THEN r.val END) AS ").append(source).append("_val");
            sql.append(",").append(NEWLINE);
        }
        
        // 2.2 生成两两对比列
        for (int i = 0; i < sources.size(); i++) {
            for (int j = i + 1; j < sources.size(); j++) {
                String s1 = sources.get(i);
                String s2 = sources.get(j);
                sql.append(INDENT).append(INDENT)
                        .append("CASE WHEN ABS(").append(NEWLINE)
                        .append(INDENT).append(INDENT).append(INDENT)
                        .append("MAX(CASE WHEN r.source = '").append(s1).append("' THEN r.val END) -").append(NEWLINE)
                        .append(INDENT).append(INDENT).append(INDENT)
                        .append("MAX(CASE WHEN r.source = '").append(s2).append("' THEN r.val END)").append(NEWLINE)
                        .append(INDENT).append(INDENT)
                        .append(") <= ").append(threshold).append(" THEN 1 ELSE 0 END AS ")
                        .append(s1).append("_eq_").append(s2).append(",").append(NEWLINE);
            }
        }

        // 2.3 生成总体检查状态
        sql.append(INDENT).append(INDENT).append("CASE WHEN ").append(NEWLINE);
        buildCheckStatusLogic(sql, sources, threshold);
        sql.append(INDENT).append(INDENT).append("THEN 1 ELSE 0 END AS check_status").append(NEWLINE);

        // 3. FROM子查询
        sql.append(INDENT).append("FROM (").append(NEWLINE);
        sql.append(INDENT).append(INDENT).append("SELECT").append(NEWLINE);

        // 3.1 股票代码（可能需要转换）
        sql.append(INDENT).append(INDENT).append(INDENT)
                .append(buildStockCodeCase(sourceMaps)).append(" AS stock_code,").append(NEWLINE);

        // 3.2 日期和来源
        sql.append(INDENT).append(INDENT).append(INDENT).append("end_date,").append(NEWLINE);
        sql.append(INDENT).append(INDENT).append(INDENT).append("source,").append(NEWLINE);

        // 3.3 JSON字段提取
        sql.append(INDENT).append(INDENT).append(INDENT)
                .append(buildJsonExtractCase(sourceMaps, metricDef.getDataType())).append(" AS val").append(NEWLINE);

        // 3.4 表名和条件
        sql.append(INDENT).append(INDENT).append("FROM ").append(tableName).append(NEWLINE);
        sql.append(INDENT).append(INDENT).append("WHERE end_date = ")
                .append(buildDateFilter(request.getDateRange(), request.getDays(), tableName)).append(NEWLINE);
        sql.append(INDENT).append(INDENT).append("AND source IN (")
                .append(buildSourceFilter(sourceMaps)).append(")").append(NEWLINE);

        sql.append(INDENT).append(") r").append(NEWLINE);

        // 4. GROUP BY
        sql.append(INDENT).append("GROUP BY r.stock_code, r.end_date").append(NEWLINE);

        sql.append(") result").append(NEWLINE);

        // 5. 如果只返回差异
        if (request.isOnlyDiff()) {
            sql.append("WHERE check_status = 0").append(NEWLINE);
        }

        sql.append("ORDER BY check_status ASC, stock_code");

        String formattedSql = sql.toString();
        String compressedSql = compressSql(formattedSql);

        return SqlBuildResult.success(compressedSql, formattedSql)
                .withMeta(AnalysisType.ACCURACY.getCode(), request.getMetricCode(), tableName, sources.size());
    }

    /**
     * 构建检查状态逻辑
     * 任意两个来源的差值小于阈值，则认为一致
     */
    private void buildCheckStatusLogic(StringBuilder sql, List<String> sources, String threshold) {
        boolean first = true;
        for (int i = 0; i < sources.size(); i++) {
            for (int j = i + 1; j < sources.size(); j++) {
                if (!first) {
                    sql.append(INDENT).append(INDENT).append(INDENT).append("OR ");
                } else {
                    sql.append(INDENT).append(INDENT).append(INDENT);
                    first = false;
                }
                String s1 = sources.get(i);
                String s2 = sources.get(j);
                sql.append("ABS(MAX(CASE WHEN r.source = '").append(s1).append("' THEN r.val END) - ")
                        .append("MAX(CASE WHEN r.source = '").append(s2).append("' THEN r.val END)) <= ")
                        .append(threshold).append(NEWLINE);
            }
        }
    }
}
