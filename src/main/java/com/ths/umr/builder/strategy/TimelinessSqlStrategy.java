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
 * 时效性分析SQL构建策略
 * 
 * 对应原SQL模板: longhu_update_time
 * 核心逻辑: TIMESTAMPDIFF(SECOND, ctime1, ctime2)
 */
@Component
public class TimelinessSqlStrategy extends BaseSqlBuilder implements SqlBuildStrategy {

    @Override
    public AnalysisType getSupportedType() {
        return AnalysisType.TIMELINESS;
    }

    @Override
    public SqlBuildResult build(SqlBuildRequest request, MetricDef metricDef, List<MetricSourceMap> sourceMaps) {
        if (sourceMaps.isEmpty()) {
            return SqlBuildResult.fail("没有找到指标的来源映射配置");
        }

        if (sourceMaps.size() < 2) {
            return SqlBuildResult.fail("时效性对比至少需要2个数据源");
        }

        String tableName = sourceMaps.get(0).getTableName();
        List<String> sources = request.getSources();

        StringBuilder sql = new StringBuilder();

        // 1. SELECT
        sql.append("SELECT").append(NEWLINE);
        sql.append(INDENT).append("stock_code,").append(NEWLINE);
        sql.append(INDENT).append("end_date,").append(NEWLINE);

        // 2. 生成每个来源的时间列
        for (int i = 0; i < sources.size(); i++) {
            String source = sources.get(i);
            MetricSourceMap map = findMapBySource(sourceMaps, source);
            
            sql.append(INDENT).append("MAX(CASE WHEN source = '").append(source).append("' THEN ");
            
            // 使用时间转换表达式
            if (map != null && map.getTimeTransform() != null && !map.getTimeTransform().isEmpty()) {
                sql.append(map.getTimeTransform());
            } else {
                sql.append("ctime");
            }
            
            sql.append(" END) AS ").append(source).append("_time,").append(NEWLINE);
        }

        // 3. 生成时间差列（以第一个来源为基准）
        String baseSource = sources.get(0);
        MetricSourceMap baseMap = findMapBySource(sourceMaps, baseSource);
        String baseTimeExpr = getTimeExpression(baseMap);

        for (int i = 1; i < sources.size(); i++) {
            String source = sources.get(i);
            MetricSourceMap map = findMapBySource(sourceMaps, source);
            String timeExpr = getTimeExpression(map);

            sql.append(INDENT).append("TIMESTAMPDIFF(SECOND,").append(NEWLINE);
            sql.append(INDENT).append(INDENT)
                    .append("MAX(CASE WHEN source = '").append(baseSource).append("' THEN ").append(baseTimeExpr).append(" END),").append(NEWLINE);
            sql.append(INDENT).append(INDENT)
                    .append("MAX(CASE WHEN source = '").append(source).append("' THEN ").append(timeExpr).append(" END)").append(NEWLINE);
            sql.append(INDENT).append(") AS ").append(source).append("_vs_").append(baseSource).append("_diff");
            
            if (i < sources.size() - 1) {
                sql.append(",");
            }
            sql.append(NEWLINE);
        }

        // 4. FROM + 子查询获取最新日期
        sql.append("FROM ").append(tableName).append(", ").append(NEWLINE);
        sql.append(INDENT).append("(SELECT MAX(end_date) AS latest_end_date FROM ").append(tableName).append(") a").append(NEWLINE);

        // 5. WHERE
        sql.append("WHERE ").append(tableName).append(".end_date = a.latest_end_date").append(NEWLINE);
        sql.append("AND source IN (").append(buildSourceFilter(sourceMaps)).append(")").append(NEWLINE);

        // 6. GROUP BY + ORDER BY
        sql.append("GROUP BY stock_code, end_date").append(NEWLINE);
        sql.append("ORDER BY ").append(sources.get(1)).append("_vs_").append(baseSource).append("_diff ASC");

        String formattedSql = sql.toString();
        String compressedSql = compressSql(formattedSql);

        return SqlBuildResult.success(compressedSql, formattedSql)
                .withMeta(AnalysisType.TIMELINESS.getCode(), request.getMetricCode(), tableName, sources.size());
    }

    private MetricSourceMap findMapBySource(List<MetricSourceMap> maps, String sourceCode) {
        return maps.stream()
                .filter(m -> m.getSourceCode().equals(sourceCode))
                .findFirst()
                .orElse(null);
    }

    private String getTimeExpression(MetricSourceMap map) {
        if (map != null && map.getTimeTransform() != null && !map.getTimeTransform().isEmpty()) {
            return map.getTimeTransform();
        }
        return "ctime";
    }
}
