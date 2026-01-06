package com.ths.umr.dto;

import lombok.Data;

/**
 * SQL生成结果DTO
 */
@Data
public class SqlBuildResult {

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 生成的SQL语句
     */
    private String sql;

    /**
     * 格式化的SQL（带换行缩进）
     */
    private String formattedSql;

    /**
     * 分析类型
     */
    private String analysisType;

    /**
     * 指标代码
     */
    private String metricCode;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 使用的表名
     */
    private String tableName;

    /**
     * 参与的数据源数量
     */
    private int sourceCount;

    public static SqlBuildResult success(String sql, String formattedSql) {
        SqlBuildResult result = new SqlBuildResult();
        result.setSuccess(true);
        result.setSql(sql);
        result.setFormattedSql(formattedSql);
        return result;
    }

    public static SqlBuildResult fail(String errorMessage) {
        SqlBuildResult result = new SqlBuildResult();
        result.setSuccess(false);
        result.setErrorMessage(errorMessage);
        return result;
    }

    public SqlBuildResult withMeta(String analysisType, String metricCode, String tableName, int sourceCount) {
        this.analysisType = analysisType;
        this.metricCode = metricCode;
        this.tableName = tableName;
        this.sourceCount = sourceCount;
        return this;
    }
}
