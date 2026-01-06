package com.ths.umr.dto;

import com.ths.umr.enums.AnalysisType;
import lombok.Data;
import java.util.List;

/**
 * SQL生成请求DTO
 */
@Data
public class SqlBuildRequest {

    /**
     * 指标代码
     */
    private String metricCode;

    /**
     * 分析类型
     */
    private AnalysisType analysisType;

    /**
     * 参与对比的数据源列表
     */
    private List<String> sources;

    /**
     * 日期范围类型: LATEST, LAST_N_DAYS
     */
    private String dateRange = "LATEST";

    /**
     * 天数（当dateRange为LAST_N_DAYS时使用）
     */
    private Integer days = 10;

    /**
     * 是否只返回差异数据
     */
    private boolean onlyDiff = false;

    /**
     * 股票代码过滤（可选）
     */
    private List<String> stockCodes;

    public static SqlBuildRequest accuracy(String metricCode, List<String> sources) {
        SqlBuildRequest request = new SqlBuildRequest();
        request.setMetricCode(metricCode);
        request.setAnalysisType(AnalysisType.ACCURACY);
        request.setSources(sources);
        return request;
    }

    public static SqlBuildRequest completeness(String metricCode, List<String> sources) {
        SqlBuildRequest request = new SqlBuildRequest();
        request.setMetricCode(metricCode);
        request.setAnalysisType(AnalysisType.COMPLETENESS);
        request.setSources(sources);
        return request;
    }

    public static SqlBuildRequest timeliness(String metricCode, List<String> sources) {
        SqlBuildRequest request = new SqlBuildRequest();
        request.setMetricCode(metricCode);
        request.setAnalysisType(AnalysisType.TIMELINESS);
        request.setSources(sources);
        return request;
    }
}
