package com.ths.umr.controller;

import com.ths.umr.dto.SqlBuildRequest;
import com.ths.umr.dto.SqlBuildResult;
import com.ths.umr.entity.MetricDef;
import com.ths.umr.enums.AnalysisType;
import com.ths.umr.service.AnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 分析API控制器
 */
@RestController
@RequestMapping("/api/analysis")
@CrossOrigin(origins = "*")
public class AnalysisController {

    @Autowired
    private AnalysisService analysisService;

    /**
     * 执行分析
     * 
     * POST /api/analysis/execute
     * {
     *   "metricCode": "price_high",
     *   "analysisType": "ACCURACY",
     *   "sources": ["nasdaq", "ainvest", "yahoo"],
     *   "dateRange": "LATEST",
     *   "onlyDiff": false
     * }
     */
    @PostMapping("/execute")
    public Map<String, Object> execute(@RequestBody AnalysisRequest request) {
        SqlBuildRequest buildRequest = new SqlBuildRequest();
        buildRequest.setMetricCode(request.getMetricCode());
        buildRequest.setAnalysisType(AnalysisType.fromCode(request.getAnalysisType()));
        buildRequest.setSources(request.getSources());
        buildRequest.setDateRange(request.getDateRange() != null ? request.getDateRange() : "LATEST");
        buildRequest.setDays(request.getDays() != null ? request.getDays() : 10);
        buildRequest.setOnlyDiff(request.isOnlyDiff());

        return analysisService.analyze(buildRequest);
    }

    /**
     * 仅生成SQL（不执行）
     * 
     * POST /api/analysis/generate-sql
     */
    @PostMapping("/generate-sql")
    public SqlBuildResult generateSql(@RequestBody AnalysisRequest request) {
        SqlBuildRequest buildRequest = new SqlBuildRequest();
        buildRequest.setMetricCode(request.getMetricCode());
        buildRequest.setAnalysisType(AnalysisType.fromCode(request.getAnalysisType()));
        buildRequest.setSources(request.getSources());
        buildRequest.setDateRange(request.getDateRange() != null ? request.getDateRange() : "LATEST");
        buildRequest.setDays(request.getDays() != null ? request.getDays() : 10);
        buildRequest.setOnlyDiff(request.isOnlyDiff());

        return analysisService.generateSql(buildRequest);
    }

    /**
     * 获取所有指标
     * 
     * GET /api/analysis/metrics
     */
    @GetMapping("/metrics")
    public List<MetricDef> getMetrics() {
        return analysisService.getAllMetrics();
    }

    /**
     * 获取指标支持的数据源
     * 
     * GET /api/analysis/metrics/{metricCode}/sources
     */
    @GetMapping("/metrics/{metricCode}/sources")
    public List<String> getMetricSources(@PathVariable String metricCode) {
        return analysisService.getMetricSources(metricCode);
    }

    /**
     * 获取所有分析类型
     * 
     * GET /api/analysis/types
     */
    @GetMapping("/types")
    public List<Map<String, String>> getAnalysisTypes() {
        return Arrays.stream(AnalysisType.values())
                .map(type -> {
                    Map<String, String> map = new HashMap<>();
                    map.put("code", type.getCode());
                    map.put("name", type.getName());
                    map.put("description", type.getDescription());
                    return map;
                })
                .collect(Collectors.toList());
    }

    /**
     * 快捷接口：准确性对比
     * 
     * GET /api/analysis/accuracy?metric=price_high&sources=nasdaq,ainvest,yahoo
     */
    @GetMapping("/accuracy")
    public Map<String, Object> accuracyAnalysis(
            @RequestParam("metric") String metricCode,
            @RequestParam("sources") String sources) {
        
        List<String> sourceList = Arrays.asList(sources.split(","));
        SqlBuildRequest request = SqlBuildRequest.accuracy(metricCode, sourceList);
        return analysisService.analyze(request);
    }

    /**
     * 快捷接口：全面性对比
     * 
     * GET /api/analysis/completeness?metric=data_volume&sources=nasdaq,ainvest
     */
    @GetMapping("/completeness")
    public Map<String, Object> completenessAnalysis(
            @RequestParam("metric") String metricCode,
            @RequestParam("sources") String sources,
            @RequestParam(value = "days", defaultValue = "10") Integer days) {
        
        List<String> sourceList = Arrays.asList(sources.split(","));
        SqlBuildRequest request = SqlBuildRequest.completeness(metricCode, sourceList);
        request.setDays(days);
        return analysisService.analyze(request);
    }

    /**
     * 快捷接口：时效性对比
     * 
     * GET /api/analysis/timeliness?metric=net_value&sources=eastmoney,ths
     */
    @GetMapping("/timeliness")
    public Map<String, Object> timelinessAnalysis(
            @RequestParam("metric") String metricCode,
            @RequestParam("sources") String sources) {
        
        List<String> sourceList = Arrays.asList(sources.split(","));
        SqlBuildRequest request = SqlBuildRequest.timeliness(metricCode, sourceList);
        return analysisService.analyze(request);
    }

    /**
     * 请求体DTO
     */
    public static class AnalysisRequest {
        private String metricCode;
        private String analysisType;
        private List<String> sources;
        private String dateRange;
        private Integer days;
        private boolean onlyDiff;

        // Getters and Setters
        public String getMetricCode() { return metricCode; }
        public void setMetricCode(String metricCode) { this.metricCode = metricCode; }
        public String getAnalysisType() { return analysisType; }
        public void setAnalysisType(String analysisType) { this.analysisType = analysisType; }
        public List<String> getSources() { return sources; }
        public void setSources(List<String> sources) { this.sources = sources; }
        public String getDateRange() { return dateRange; }
        public void setDateRange(String dateRange) { this.dateRange = dateRange; }
        public Integer getDays() { return days; }
        public void setDays(Integer days) { this.days = days; }
        public boolean isOnlyDiff() { return onlyDiff; }
        public void setOnlyDiff(boolean onlyDiff) { this.onlyDiff = onlyDiff; }
    }
}
