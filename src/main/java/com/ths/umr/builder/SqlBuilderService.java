package com.ths.umr.builder;

import com.ths.umr.dto.SqlBuildRequest;
import com.ths.umr.dto.SqlBuildResult;
import com.ths.umr.entity.MetricDef;
import com.ths.umr.entity.MetricSourceMap;
import com.ths.umr.repository.MetricDefRepository;
import com.ths.umr.repository.MetricSourceMapRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * SQL构建服务
 * 路由层核心，根据分析类型分发到对应的策略
 */
@Service
public class SqlBuilderService {

    private static final Logger logger = LoggerFactory.getLogger(SqlBuilderService.class);

    @Autowired
    private MetricDefRepository metricDefRepository;

    @Autowired
    private MetricSourceMapRepository sourceMapRepository;

    @Autowired
    private List<SqlBuildStrategy> strategies;

    /**
     * 策略映射表，按分析类型索引
     */
    private Map<String, SqlBuildStrategy> strategyMap = new HashMap<>();

    /**
     * 初始化策略映射
     */
    @PostConstruct
    public void init() {
        for (SqlBuildStrategy strategy : strategies) {
            strategyMap.put(strategy.getSupportedType().getCode(), strategy);
            logger.info("注册SQL构建策略: {} -> {}", 
                    strategy.getSupportedType().getCode(), 
                    strategy.getClass().getSimpleName());
        }
    }

    /**
     * 根据请求构建SQL
     * 
     * @param request 构建请求
     * @return 构建结果
     */
    public SqlBuildResult build(SqlBuildRequest request) {
        logger.info("开始构建SQL: metricCode={}, analysisType={}, sources={}", 
                request.getMetricCode(), 
                request.getAnalysisType(),
                request.getSources());

        // 1. 校验请求
        SqlBuildResult validationResult = validateRequest(request);
        if (validationResult != null) {
            return validationResult;
        }

        // 2. 获取指标定义
        Optional<MetricDef> metricDefOpt = metricDefRepository.findActiveByCode(request.getMetricCode());
        if (!metricDefOpt.isPresent()) {
            return SqlBuildResult.fail("指标不存在或已停用: " + request.getMetricCode());
        }
        MetricDef metricDef = metricDefOpt.get();

        // 3. 检查指标是否支持该分析类型
        if (!metricDef.supportsAnalysisType(request.getAnalysisType().getCode())) {
            return SqlBuildResult.fail(String.format("指标 %s 不支持 %s 分析类型", 
                    request.getMetricCode(), request.getAnalysisType().getName()));
        }

        // 4. 获取来源映射
        List<MetricSourceMap> sourceMaps = sourceMapRepository.findByMetricCodeAndSources(
                request.getMetricCode(), request.getSources());
        
        if (sourceMaps.isEmpty()) {
            return SqlBuildResult.fail("没有找到指定来源的映射配置");
        }

        // 5. 获取对应的策略
        SqlBuildStrategy strategy = strategyMap.get(request.getAnalysisType().getCode());
        if (strategy == null) {
            return SqlBuildResult.fail("不支持的分析类型: " + request.getAnalysisType());
        }

        // 6. 执行构建
        try {
            SqlBuildResult result = strategy.build(request, metricDef, sourceMaps);
            logger.info("SQL构建成功: {}", result.isSuccess());
            return result;
        } catch (Exception e) {
            logger.error("SQL构建异常", e);
            return SqlBuildResult.fail("SQL构建异常: " + e.getMessage());
        }
    }

    /**
     * 校验请求参数
     */
    private SqlBuildResult validateRequest(SqlBuildRequest request) {
        if (request.getMetricCode() == null || request.getMetricCode().isEmpty()) {
            return SqlBuildResult.fail("指标代码不能为空");
        }
        if (request.getAnalysisType() == null) {
            return SqlBuildResult.fail("分析类型不能为空");
        }
        if (request.getSources() == null || request.getSources().isEmpty()) {
            return SqlBuildResult.fail("数据源列表不能为空");
        }
        if (request.getSources().size() < 2) {
            return SqlBuildResult.fail("数据源至少需要2个才能进行对比");
        }
        return null;
    }

    /**
     * 获取指标支持的所有来源
     */
    public List<String> getAvailableSources(String metricCode) {
        return sourceMapRepository.findSourceCodesByMetricCode(metricCode);
    }

    /**
     * 获取所有启用的指标
     */
    public List<MetricDef> getAllMetrics() {
        return metricDefRepository.findAllActive();
    }
}
