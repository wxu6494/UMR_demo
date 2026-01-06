package com.ths.umr.enums;

/**
 * 分析类型枚举
 */
public enum AnalysisType {

    /**
     * 全面性分析 - 对比数据量
     * 对应SQL: COUNT(*), SUM(JSON_LENGTH)
     */
    COMPLETENESS("COMPLETENESS", "全面性", "对比各数据源的数据量和覆盖度"),

    /**
     * 时效性分析 - 对比更新时间
     * 对应SQL: TIMESTAMPDIFF(SECOND, ctime1, ctime2)
     */
    TIMELINESS("TIMELINESS", "时效性", "对比各数据源的数据更新速度"),

    /**
     * 准确性分析 - 对比数据值差异
     * 对应SQL: ABS(val1 - val2) <= threshold
     */
    ACCURACY("ACCURACY", "准确性", "对比各数据源的数据值是否一致");

    private final String code;
    private final String name;
    private final String description;

    AnalysisType(String code, String name, String description) {
        this.code = code;
        this.name = name;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public static AnalysisType fromCode(String code) {
        for (AnalysisType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown analysis type: " + code);
    }
}
