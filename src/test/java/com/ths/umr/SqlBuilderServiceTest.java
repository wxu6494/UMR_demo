package com.ths.umr;

import com.ths.umr.builder.SqlBuilderService;
import com.ths.umr.dto.SqlBuildRequest;
import com.ths.umr.dto.SqlBuildResult;
import com.ths.umr.enums.AnalysisType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SQL构建服务测试
 */
@SpringBootTest
public class SqlBuilderServiceTest {

    @Autowired
    private SqlBuilderService sqlBuilderService;

    /**
     * 测试准确性分析SQL生成
     */
    @Test
    public void testAccuracySqlBuild() {
        SqlBuildRequest request = new SqlBuildRequest();
        request.setMetricCode("price_high");
        request.setAnalysisType(AnalysisType.ACCURACY);
        request.setSources(Arrays.asList("nasdaq", "ainvest", "yahoo"));
        request.setDateRange("LATEST");

        SqlBuildResult result = sqlBuilderService.build(request);

        assertTrue(result.isSuccess(), "SQL构建应该成功");
        assertNotNull(result.getSql(), "SQL不应为空");
        assertNotNull(result.getFormattedSql(), "格式化SQL不应为空");
        
        // 验证SQL包含关键元素
        String sql = result.getSql();
        assertTrue(sql.contains("check_status"), "应包含check_status");
        assertTrue(sql.contains("nasdaq"), "应包含nasdaq");
        assertTrue(sql.contains("ainvest"), "应包含ainvest");
        assertTrue(sql.contains("JSON_EXTRACT"), "应包含JSON_EXTRACT");
        
        System.out.println("=== 准确性分析SQL ===");
        System.out.println(result.getFormattedSql());
    }

    /**
     * 测试全面性分析SQL生成
     */
    @Test
    public void testCompletenessSqlBuild() {
        SqlBuildRequest request = new SqlBuildRequest();
        request.setMetricCode("data_volume");
        request.setAnalysisType(AnalysisType.COMPLETENESS);
        request.setSources(Arrays.asList("nasdaq", "ainvest", "yahoo", "investing"));
        request.setDays(10);

        SqlBuildResult result = sqlBuilderService.build(request);

        assertTrue(result.isSuccess(), "SQL构建应该成功");
        
        String sql = result.getSql();
        assertTrue(sql.contains("record_count"), "应包含record_count");
        assertTrue(sql.contains("detail_data_count"), "应包含detail_data_count");
        assertTrue(sql.contains("COUNT(*)"), "应包含COUNT(*)");
        assertTrue(sql.contains("JSON_LENGTH"), "应包含JSON_LENGTH");
        
        System.out.println("=== 全面性分析SQL ===");
        System.out.println(result.getFormattedSql());
    }

    /**
     * 测试时效性分析SQL生成
     */
    @Test
    public void testTimelinessSqlBuild() {
        SqlBuildRequest request = new SqlBuildRequest();
        request.setMetricCode("net_value");
        request.setAnalysisType(AnalysisType.TIMELINESS);
        request.setSources(Arrays.asList("eastmoney", "ths"));

        SqlBuildResult result = sqlBuilderService.build(request);

        assertTrue(result.isSuccess(), "SQL构建应该成功");
        
        String sql = result.getSql();
        assertTrue(sql.contains("TIMESTAMPDIFF"), "应包含TIMESTAMPDIFF");
        assertTrue(sql.contains("_time"), "应包含时间列");
        assertTrue(sql.contains("_diff"), "应包含时间差列");
        
        System.out.println("=== 时效性分析SQL ===");
        System.out.println(result.getFormattedSql());
    }

    /**
     * 测试参数校验
     */
    @Test
    public void testValidation() {
        // 测试空指标代码
        SqlBuildRequest request1 = new SqlBuildRequest();
        request1.setAnalysisType(AnalysisType.ACCURACY);
        request1.setSources(Arrays.asList("nasdaq", "ainvest"));
        
        SqlBuildResult result1 = sqlBuilderService.build(request1);
        assertFalse(result1.isSuccess());
        assertTrue(result1.getErrorMessage().contains("指标代码"));

        // 测试来源数量不足
        SqlBuildRequest request2 = new SqlBuildRequest();
        request2.setMetricCode("price_high");
        request2.setAnalysisType(AnalysisType.ACCURACY);
        request2.setSources(Arrays.asList("nasdaq")); // 只有一个来源
        
        SqlBuildResult result2 = sqlBuilderService.build(request2);
        assertFalse(result2.isSuccess());
        assertTrue(result2.getErrorMessage().contains("至少需要2个"));
    }

    /**
     * 测试不存在的指标
     */
    @Test
    public void testNonExistentMetric() {
        SqlBuildRequest request = new SqlBuildRequest();
        request.setMetricCode("non_existent_metric");
        request.setAnalysisType(AnalysisType.ACCURACY);
        request.setSources(Arrays.asList("nasdaq", "ainvest"));

        SqlBuildResult result = sqlBuilderService.build(request);
        
        assertFalse(result.isSuccess());
        assertTrue(result.getErrorMessage().contains("不存在"));
    }
}
