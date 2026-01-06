package com.ths.umr.repository;

import com.ths.umr.entity.MetricDef;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 指标定义数据访问层
 */
@Repository
public interface MetricDefRepository extends JpaRepository<MetricDef, String> {

    /**
     * 根据指标代码查询启用的指标
     */
    Optional<MetricDef> findByMetricCodeAndStatus(String metricCode, Integer status);

    /**
     * 查询所有启用的指标
     */
    List<MetricDef> findByStatus(Integer status);

    /**
     * 查询支持指定分析类型的指标
     */
    @Query("SELECT m FROM MetricDef m WHERE m.status = 1 AND m.analysisTypes LIKE %?1%")
    List<MetricDef> findByAnalysisType(String analysisType);

    /**
     * 根据指标代码查询（默认启用状态）
     */
    default Optional<MetricDef> findActiveByCode(String metricCode) {
        return findByMetricCodeAndStatus(metricCode, 1);
    }

    /**
     * 查询所有启用的指标
     */
    default List<MetricDef> findAllActive() {
        return findByStatus(1);
    }
}
