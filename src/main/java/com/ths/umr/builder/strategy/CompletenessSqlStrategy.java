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
 * 全面性分析SQL构建策略
 * 
 * 对应原SQL模板: longhu_update_count, quote_update_count
 * 核心逻辑: COUNT(*), SUM(JSON_LENGTH)
 */
@Component
public class CompletenessSqlStrategy extends BaseSqlBuilder implements SqlBuildStrategy {

    @Override
    public AnalysisType getSupportedType() {
        return AnalysisType.COMPLETENESS;
    }

    @Override
    public SqlBuildResult build(SqlBuildRequest request, MetricDef metricDef, List<MetricSourceMap> sourceMaps) {
        if (sourceMaps.isEmpty()) {
            return SqlBuildResult.fail("没有找到指标的来源映射配置");
        }

        String tableName = sourceMaps.get(0).getTableName();
        List<String> sources = request.getSources();

        StringBuilder sql = new StringBuilder();

        // 1. 外层查询
        sql.append("SELECT").append(NEWLINE);
        sql.append(INDENT).append("end_date AS date,").append(NEWLINE);

        // 2. 生成每个来源的统计列
        for (int i = 0; i < sources.size(); i++) {
            String source = sources.get(i);
            
            // 记录数
            sql.append(INDENT)
                    .append("MAX(CASE WHEN source = '").append(source)
                    .append("' THEN record_count END) AS ").append(source).append("_record_count,").append(NEWLINE);
            
            // 字段数（JSON长度）
            sql.append(INDENT)
                    .append("MAX(CASE WHEN source = '").append(source)
                    .append("' THEN detail_data_count END) AS ").append(source).append("_detail_count");
            
            if (i < sources.size() - 1) {
                sql.append(",");
            }
            sql.append(NEWLINE);
        }

        // 3. FROM子查询
        sql.append("FROM (").append(NEWLINE);
        sql.append(INDENT).append("SELECT").append(NEWLINE);
        sql.append(INDENT).append(INDENT).append("source,").append(NEWLINE);
        sql.append(INDENT).append(INDENT).append("end_date,").append(NEWLINE);
        sql.append(INDENT).append(INDENT).append("COUNT(*) AS record_count,").append(NEWLINE);
        sql.append(INDENT).append(INDENT).append("SUM(JSON_LENGTH(detail_data)) AS detail_data_count").append(NEWLINE);

        // 4. 表名和条件
        sql.append(INDENT).append("FROM ").append(tableName).append(NEWLINE);
        sql.append(INDENT).append("WHERE end_date >= DATE_SUB(CURDATE(), INTERVAL ")
                .append(request.getDays() != null ? request.getDays() : 10).append(" DAY)").append(NEWLINE);
        sql.append(INDENT).append("AND source IN (").append(buildSourceFilter(sourceMaps)).append(")").append(NEWLINE);

        // 5. GROUP BY
        sql.append(INDENT).append("GROUP BY source, end_date").append(NEWLINE);
        sql.append(") AS source_data").append(NEWLINE);

        // 6. 外层GROUP BY
        sql.append("GROUP BY end_date").append(NEWLINE);
        sql.append("ORDER BY end_date DESC");

        String formattedSql = sql.toString();
        String compressedSql = compressSql(formattedSql);

        return SqlBuildResult.success(compressedSql, formattedSql)
                .withMeta(AnalysisType.COMPLETENESS.getCode(), request.getMetricCode(), tableName, sources.size());
    }
}
