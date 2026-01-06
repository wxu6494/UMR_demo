package com.ths.umr.service;

import com.ths.umr.entity.MetricDef;
import com.ths.umr.repository.MetricDefRepository;
import com.ths.umr.repository.MetricSourceMapRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 指标定义服务
 * 处理指标的增删改查业务逻辑
 */
@Service
public class MetricDefService {

    @Autowired
    private MetricDefRepository metricDefRepository;

    @Autowired
    private MetricSourceMapRepository sourceMapRepository;

    /**
     * 查询所有指标
     */
    public List<MetricDef> findAll() {
        return metricDefRepository.findAll();
    }

    /**
     * 查询所有启用的指标
     */
    public List<MetricDef> findAllActive() {
        return metricDefRepository.findAllActive();
    }

    /**
     * 根据代码查询指标
     */
    public Optional<MetricDef> findByCode(String code) {
        return metricDefRepository.findById(code);
    }

    /**
     * 根据分析类型查询指标
     */
    public List<MetricDef> findByAnalysisType(String analysisType) {
        return metricDefRepository.findByAnalysisType(analysisType);
    }

    /**
     * 检查指标是否存在
     */
    public boolean exists(String code) {
        return metricDefRepository.existsById(code);
    }

    /**
     * 创建指标
     */
    @Transactional
    public MetricDef create(MetricDef metricDef) {
        if (metricDefRepository.existsById(metricDef.getMetricCode())) {
            throw new IllegalArgumentException("指标代码已存在: " + metricDef.getMetricCode());
        }
        return metricDefRepository.save(metricDef);
    }

    /**
     * 更新指标
     */
    @Transactional
    public MetricDef update(String code, MetricDef metricDef) {
        if (!metricDefRepository.existsById(code)) {
            throw new IllegalArgumentException("指标不存在: " + code);
        }
        metricDef.setMetricCode(code);
        return metricDefRepository.save(metricDef);
    }

    /**
     * 删除指标（级联删除关联的来源映射）
     */
    @Transactional
    public void delete(String code) {
        if (!metricDefRepository.existsById(code)) {
            throw new IllegalArgumentException("指标不存在: " + code);
        }
        // 先删除关联的来源映射
        sourceMapRepository.findByMetricCode(code).forEach(map -> 
            sourceMapRepository.deleteById(map.getId())
        );
        // 再删除指标
        metricDefRepository.deleteById(code);
    }

    /**
     * 启用/停用指标
     */
    @Transactional
    public MetricDef toggleStatus(String code, boolean enabled) {
        MetricDef metricDef = metricDefRepository.findById(code)
                .orElseThrow(() -> new IllegalArgumentException("指标不存在: " + code));
        metricDef.setStatus(enabled ? 1 : 0);
        return metricDefRepository.save(metricDef);
    }
}
