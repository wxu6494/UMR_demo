package com.ths.umr.builder;

import com.ths.umr.dto.SqlBuildRequest;
import com.ths.umr.dto.SqlBuildResult;
import com.ths.umr.entity.MetricDef;
import com.ths.umr.entity.MetricSourceMap;
import com.ths.umr.enums.AnalysisType;

import java.util.List;

/**
 * SQL构建策略接口
 * 使用策略模式，每种分析类型对应一个实现
 */
public interface SqlBuildStrategy {

    /**
     * 获取支持的分析类型
     */
    AnalysisType getSupportedType();

    /**
     * 构建SQL
     * 
     * @param request 构建请求
     * @param metricDef 指标定义
     * @param sourceMaps 来源映射列表
     * @return 构建结果
     */
    SqlBuildResult build(SqlBuildRequest request, MetricDef metricDef, List<MetricSourceMap> sourceMaps);

    /**
     * 判断是否支持该请求
     */
    default boolean supports(SqlBuildRequest request) {
        return getSupportedType() == request.getAnalysisType();
    }
}
