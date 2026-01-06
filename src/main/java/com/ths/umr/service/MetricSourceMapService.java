package com.ths.umr.service;

import com.ths.umr.entity.MetricSourceMap;
import com.ths.umr.repository.MetricSourceMapRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 指标来源映射服务
 * 处理来源映射的增删改查业务逻辑
 */
@Service
public class MetricSourceMapService {

    @Autowired
    private MetricSourceMapRepository sourceMapRepository;

    /**
     * 查询所有映射
     */
    public List<MetricSourceMap> findAll() {
        return sourceMapRepository.findAll();
    }

    /**
     * 根据ID查询映射
     */
    public Optional<MetricSourceMap> findById(Integer id) {
        return sourceMapRepository.findById(id);
    }

    /**
     * 根据指标代码查询映射
     */
    public List<MetricSourceMap> findByMetricCode(String metricCode) {
        return sourceMapRepository.findByMetricCode(metricCode);
    }

    /**
     * 根据来源代码查询映射
     */
    public List<MetricSourceMap> findBySourceCode(String sourceCode) {
        return sourceMapRepository.findBySourceCode(sourceCode);
    }

    /**
     * 获取所有不重复的来源代码
     */
    public List<String> findAllDistinctSourceCodes() {
        return sourceMapRepository.findAllDistinctSourceCodes();
    }

    /**
     * 检查映射是否存在
     */
    public boolean exists(Integer id) {
        return sourceMapRepository.existsById(id);
    }

    /**
     * 检查 metric_code + source_code 组合是否已存在
     */
    public boolean existsByMetricAndSource(String metricCode, String sourceCode) {
        List<MetricSourceMap> existing = sourceMapRepository.findByMetricCodeAndSources(
                metricCode, List.of(sourceCode));
        return !existing.isEmpty();
    }

    /**
     * 创建映射
     */
    @Transactional
    public MetricSourceMap create(MetricSourceMap sourceMap) {
        if (existsByMetricAndSource(sourceMap.getMetricCode(), sourceMap.getSourceCode())) {
            throw new IllegalArgumentException(String.format(
                    "映射已存在: %s + %s", sourceMap.getMetricCode(), sourceMap.getSourceCode()));
        }
        return sourceMapRepository.save(sourceMap);
    }

    /**
     * 批量创建映射
     */
    @Transactional
    public List<MetricSourceMap> batchCreate(List<MetricSourceMap> sourceMaps) {
        return sourceMapRepository.saveAll(sourceMaps);
    }

    /**
     * 更新映射
     */
    @Transactional
    public MetricSourceMap update(Integer id, MetricSourceMap sourceMap) {
        if (!sourceMapRepository.existsById(id)) {
            throw new IllegalArgumentException("映射不存在: " + id);
        }
        sourceMap.setId(id);
        return sourceMapRepository.save(sourceMap);
    }

    /**
     * 删除映射
     */
    @Transactional
    public void delete(Integer id) {
        if (!sourceMapRepository.existsById(id)) {
            throw new IllegalArgumentException("映射不存在: " + id);
        }
        sourceMapRepository.deleteById(id);
    }

    /**
     * 启用/停用映射
     */
    @Transactional
    public MetricSourceMap toggleStatus(Integer id, boolean enabled) {
        MetricSourceMap sourceMap = sourceMapRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("映射不存在: " + id));
        sourceMap.setStatus(enabled ? 1 : 0);
        return sourceMapRepository.save(sourceMap);
    }
}
