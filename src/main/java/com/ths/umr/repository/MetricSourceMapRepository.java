package com.ths.umr.repository;

import com.ths.umr.entity.MetricSourceMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 指标来源映射数据访问层
 */
@Repository
public interface MetricSourceMapRepository extends JpaRepository<MetricSourceMap, Integer> {

    /**
     * 根据指标代码查询所有启用的映射
     */
    List<MetricSourceMap> findByMetricCodeAndStatusOrderByPriorityDesc(String metricCode, Integer status);

    /**
     * 根据指标代码和来源列表查询映射
     */
    @Query("SELECT m FROM MetricSourceMap m WHERE m.metricCode = :metricCode " +
           "AND m.sourceCode IN :sources AND m.status = 1 ORDER BY m.priority DESC")
    List<MetricSourceMap> findByMetricCodeAndSources(
            @Param("metricCode") String metricCode,
            @Param("sources") List<String> sources);

    /**
     * 根据指标代码和来源代码查询唯一映射
     */
    Optional<MetricSourceMap> findByMetricCodeAndSourceCodeAndStatus(
            String metricCode, String sourceCode, Integer status);

    /**
     * 查询指定表名的所有映射
     */
    List<MetricSourceMap> findByTableNameAndStatus(String tableName, Integer status);

    /**
     * 查询指定来源的所有映射
     */
    List<MetricSourceMap> findBySourceCodeAndStatus(String sourceCode, Integer status);

    /**
     * 获取指标的所有来源代码
     */
    @Query("SELECT DISTINCT m.sourceCode FROM MetricSourceMap m WHERE m.metricCode = :metricCode AND m.status = 1")
    List<String> findSourceCodesByMetricCode(@Param("metricCode") String metricCode);

    /**
     * 根据指标代码查询所有启用的映射（简化方法）
     */
    default List<MetricSourceMap> findActiveByMetricCode(String metricCode) {
        return findByMetricCodeAndStatusOrderByPriorityDesc(metricCode, 1);
    }

    /**
     * 根据指标代码查询所有映射（不限状态）
     */
    List<MetricSourceMap> findByMetricCode(String metricCode);

    /**
     * 根据来源代码查询所有映射（不限状态）
     */
    List<MetricSourceMap> findBySourceCode(String sourceCode);

    /**
     * 获取所有不重复的来源代码
     */
    @Query("SELECT DISTINCT m.sourceCode FROM MetricSourceMap m ORDER BY m.sourceCode")
    List<String> findAllDistinctSourceCodes();
}
