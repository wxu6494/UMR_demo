package com.ths.umr.repository;

import com.ths.umr.entity.AnalysisTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 分析任务数据访问层
 */
@Repository
public interface AnalysisTaskRepository extends JpaRepository<AnalysisTask, Long> {

    /**
     * 根据状态查询任务
     */
    List<AnalysisTask> findByStatusOrderByCreatedAtDesc(String status);

    /**
     * 根据指标代码查询任务
     */
    List<AnalysisTask> findByMetricCodeOrderByCreatedAtDesc(String metricCode);

    /**
     * 根据分析类型查询任务
     */
    List<AnalysisTask> findByAnalysisTypeOrderByCreatedAtDesc(String analysisType);

    /**
     * 查询最近的任务
     */
    @Query("SELECT t FROM AnalysisTask t WHERE t.createdAt >= :since ORDER BY t.createdAt DESC")
    List<AnalysisTask> findRecentTasks(@Param("since") LocalDateTime since);

    /**
     * 查询待执行的任务
     */
    default List<AnalysisTask> findPendingTasks() {
        return findByStatusOrderByCreatedAtDesc("PENDING");
    }
}
