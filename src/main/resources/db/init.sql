-- =====================================================
-- 指标路由系统数据库初始化脚本
-- 数据库名: umr_demo
-- =====================================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS `umr_demo` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `umr_demo`;

-- =====================================================
-- 1. 指标定义表 (metric_def)
-- 描述: 定义"我们要对比什么"
-- =====================================================
DROP TABLE IF EXISTS `metric_def`;
CREATE TABLE `metric_def` (
  `metric_code` varchar(50) NOT NULL COMMENT '指标代码，如: price_high, net_value',
  `metric_name` varchar(100) NOT NULL COMMENT '指标名称',
  `metric_desc` varchar(500) DEFAULT NULL COMMENT '指标描述',
  `data_type` varchar(20) DEFAULT 'decimal' COMMENT '数据类型: decimal, string, integer',
  `threshold` decimal(10,4) DEFAULT 0.0100 COMMENT '对比容错阈值(对应SQL中的ABS<=0.01)',
  `analysis_types` varchar(100) DEFAULT 'ACCURACY' COMMENT '支持的分析类型，逗号分隔: COMPLETENESS,TIMELINESS,ACCURACY',
  `status` tinyint(1) DEFAULT 1 COMMENT '状态: 0-停用, 1-启用',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`metric_code`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='指标定义表';

-- =====================================================
-- 2. 指标来源映射表 (metric_source_map)
-- 描述: 定义"数据去哪里找"，这是路由的核心
-- =====================================================
DROP TABLE IF EXISTS `metric_source_map`;
CREATE TABLE `metric_source_map` (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `metric_code` varchar(50) NOT NULL COMMENT '关联指标代码',
  `source_code` varchar(50) NOT NULL COMMENT '数据来源代码，如: nasdaq, ths, eastmoney',
  `source_name` varchar(100) DEFAULT NULL COMMENT '数据来源名称',
  `table_name` varchar(50) NOT NULL COMMENT '物理表名，如: quote, longhu',
  `field_path` varchar(100) NOT NULL COMMENT 'JSON路径，如: $.high，* 表示整表统计',
  `code_transform` varchar(200) DEFAULT NULL COMMENT '股票代码转换规则，如: REPLACE(stock_code, \"/\", \".\")',
  `time_transform` varchar(200) DEFAULT NULL COMMENT '时间字段转换规则，如: CONVERT_TZ(ctime, \"+00:00\", \"+08:00\")',
  `filter_condition` varchar(500) DEFAULT NULL COMMENT '额外过滤条件，如: source = \"nasdaq\"',
  `priority` int(11) DEFAULT 0 COMMENT '优先级，数值越大优先级越高',
  `status` tinyint(1) DEFAULT 1 COMMENT '状态: 0-停用, 1-启用',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_metric_source` (`metric_code`, `source_code`),
  KEY `idx_metric_code` (`metric_code`),
  KEY `idx_source_code` (`source_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='指标来源映射表';

-- =====================================================
-- 3. 分析任务表 (analysis_task)
-- 描述: 记录每次分析任务的执行情况
-- =====================================================
DROP TABLE IF EXISTS `analysis_task`;
CREATE TABLE `analysis_task` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_name` varchar(100) NOT NULL COMMENT '任务名称',
  `metric_code` varchar(50) NOT NULL COMMENT '指标代码',
  `analysis_type` varchar(20) NOT NULL COMMENT '分析类型: COMPLETENESS, TIMELINESS, ACCURACY',
  `sources` varchar(500) NOT NULL COMMENT '参与对比的数据源，JSON数组格式',
  `generated_sql` text COMMENT '生成的SQL语句',
  `status` varchar(20) DEFAULT 'PENDING' COMMENT '任务状态: PENDING, RUNNING, SUCCESS, FAILED',
  `result_summary` text COMMENT '结果摘要，JSON格式',
  `error_message` text COMMENT '错误信息',
  `start_time` timestamp NULL DEFAULT NULL COMMENT '开始时间',
  `end_time` timestamp NULL DEFAULT NULL COMMENT '结束时间',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_metric_code` (`metric_code`),
  KEY `idx_analysis_type` (`analysis_type`),
  KEY `idx_status` (`status`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分析任务表';

-- =====================================================
-- 4. 模拟数据表 - quote (行情数据)
-- 描述: 与组长系统中的quote表结构一致
-- =====================================================
DROP TABLE IF EXISTS `quote`;
CREATE TABLE `quote` (
  `id` bigint(64) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键id',
  `unique_id` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '唯一ID由SOURCE+Stockcode+DATE构成',
  `ctime` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '抓取时间',
  `detail_data` json DEFAULT NULL COMMENT '明细数据',
  `end_date` varchar(15) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '数据截止日',
  `source` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '来源',
  `stock_code` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '股票代码',
  `rtime` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uniq_index` (`unique_id`),
  KEY `idx_ctime` (`ctime`),
  KEY `idx_stock_code_date` (`stock_code`, `end_date`),
  KEY `idx_source_date` (`source`, `end_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='美股行情数据';

-- =====================================================
-- 5. 模拟数据表 - longhu (龙虎榜数据)
-- 描述: 与组长系统中的longhu表结构一致
-- =====================================================
DROP TABLE IF EXISTS `longhu`;
CREATE TABLE `longhu` (
  `id` bigint(64) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键id',
  `unique_id` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '唯一ID由SOURCE+Stockcode+DATE构成',
  `ctime` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '抓取时间',
  `detail_data` json DEFAULT NULL COMMENT '明细数据',
  `end_date` varchar(15) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '数据截止日',
  `source` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '来源',
  `stock_code` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '股票代码',
  `rtime` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uniq_index` (`unique_id`),
  KEY `idx_ctime` (`ctime`),
  KEY `idx_stock_code_date` (`stock_code`, `end_date`),
  KEY `idx_source_date` (`source`, `end_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='龙虎榜数据';

-- =====================================================
-- 插入示例数据
-- =====================================================

-- 1. 指标定义
INSERT INTO `metric_def` (`metric_code`, `metric_name`, `metric_desc`, `data_type`, `threshold`, `analysis_types`) VALUES
('price_high', '股票最高价', '当日股票最高成交价格', 'decimal', 0.0100, 'ACCURACY,COMPLETENESS'),
('price_low', '股票最低价', '当日股票最低成交价格', 'decimal', 0.0100, 'ACCURACY,COMPLETENESS'),
('price_close', '股票收盘价', '当日股票收盘价格', 'decimal', 0.0100, 'ACCURACY,COMPLETENESS'),
('price_open', '股票开盘价', '当日股票开盘价格', 'decimal', 0.0100, 'ACCURACY,COMPLETENESS'),
('net_value', '净买入额', '龙虎榜净买入金额', 'decimal', 0.0010, 'ACCURACY,TIMELINESS'),
('data_volume', '数据量统计', '数据全面性统计指标', 'integer', 0.0000, 'COMPLETENESS');

-- 2. 指标来源映射 - quote表相关
INSERT INTO `metric_source_map` (`metric_code`, `source_code`, `source_name`, `table_name`, `field_path`, `code_transform`, `priority`) VALUES
-- 最高价映射
('price_high', 'nasdaq', 'NASDAQ官方', 'quote', '$.high', 'REPLACE(stock_code, \"/\", \".\")', 100),
('price_high', 'ainvest', 'AInvest', 'quote', '$.high', NULL, 90),
('price_high', 'yahoo', 'Yahoo Finance', 'quote', '$.high', NULL, 80),
('price_high', 'investing', 'Investing.com', 'quote', '$.high', NULL, 70),

-- 最低价映射
('price_low', 'nasdaq', 'NASDAQ官方', 'quote', '$.low', 'REPLACE(stock_code, \"/\", \".\")', 100),
('price_low', 'ainvest', 'AInvest', 'quote', '$.low', NULL, 90),
('price_low', 'yahoo', 'Yahoo Finance', 'quote', '$.low', NULL, 80),
('price_low', 'investing', 'Investing.com', 'quote', '$.low', NULL, 70),

-- 收盘价映射
('price_close', 'nasdaq', 'NASDAQ官方', 'quote', '$.close', 'REPLACE(stock_code, \"/\", \".\")', 100),
('price_close', 'ainvest', 'AInvest', 'quote', '$.close', NULL, 90),
('price_close', 'yahoo', 'Yahoo Finance', 'quote', '$.close', NULL, 80),

-- 数据量统计
('data_volume', 'nasdaq', 'NASDAQ官方', 'quote', '*', NULL, 100),
('data_volume', 'ainvest', 'AInvest', 'quote', '*', NULL, 90),
('data_volume', 'yahoo', 'Yahoo Finance', 'quote', '*', NULL, 80),
('data_volume', 'investing', 'Investing.com', 'quote', '*', NULL, 70);

-- 3. 指标来源映射 - longhu表相关
INSERT INTO `metric_source_map` (`metric_code`, `source_code`, `source_name`, `table_name`, `field_path`, `time_transform`, `priority`) VALUES
('net_value', 'eastmoney', '东方财富', 'longhu', '$.net_value', 'CONVERT_TZ(ctime, \"+00:00\", \"+08:00\")', 100),
('net_value', 'ths', '同花顺', 'longhu', '$.net_value', 'CONVERT_TZ(ctime, \"+00:00\", \"+08:00\")', 90);

-- 4. 模拟quote表数据
INSERT INTO `quote` (`unique_id`, `ctime`, `detail_data`, `end_date`, `source`, `stock_code`) VALUES
-- AAPL数据
('nasdaq_AAPL_2026-01-03', '2026-01-03 14:30:00', '{"high": 195.50, "low": 192.30, "open": 193.00, "close": 194.80, "volume": 45000000}', '2026-01-03', 'nasdaq', 'AAPL'),
('ainvest_AAPL_2026-01-03', '2026-01-03 14:35:00', '{"high": 195.50, "low": 192.30, "open": 193.00, "close": 194.80, "volume": 45000000}', '2026-01-03', 'ainvest', 'AAPL'),
('yahoo_AAPL_2026-01-03', '2026-01-03 14:32:00', '{"high": 195.51, "low": 192.30, "open": 193.00, "close": 194.80, "volume": 45000000}', '2026-01-03', 'yahoo', 'AAPL'),
('investing_AAPL_2026-01-03', '2026-01-03 14:40:00', '{"high": 195.50, "low": 192.31, "open": 193.00, "close": 194.80, "volume": 45000000}', '2026-01-03', 'investing', 'AAPL'),

-- GOOGL数据
('nasdaq_GOOGL_2026-01-03', '2026-01-03 14:30:00', '{"high": 142.80, "low": 140.20, "open": 141.00, "close": 142.50, "volume": 25000000}', '2026-01-03', 'nasdaq', 'GOOGL'),
('ainvest_GOOGL_2026-01-03', '2026-01-03 14:35:00', '{"high": 142.80, "low": 140.20, "open": 141.00, "close": 142.50, "volume": 25000000}', '2026-01-03', 'ainvest', 'GOOGL'),
('yahoo_GOOGL_2026-01-03', '2026-01-03 14:32:00', '{"high": 142.80, "low": 140.20, "open": 141.00, "close": 142.50, "volume": 25000000}', '2026-01-03', 'yahoo', 'GOOGL'),

-- MSFT数据 (故意制造差异用于测试)
('nasdaq_MSFT_2026-01-03', '2026-01-03 14:30:00', '{"high": 378.50, "low": 375.20, "open": 376.00, "close": 378.00, "volume": 30000000}', '2026-01-03', 'nasdaq', 'MSFT'),
('ainvest_MSFT_2026-01-03', '2026-01-03 14:35:00', '{"high": 378.55, "low": 375.20, "open": 376.00, "close": 378.00, "volume": 30000000}', '2026-01-03', 'ainvest', 'MSFT'),
('yahoo_MSFT_2026-01-03', '2026-01-03 14:32:00', '{"high": 379.00, "low": 375.20, "open": 376.00, "close": 378.00, "volume": 30000000}', '2026-01-03', 'yahoo', 'MSFT');

-- 5. 模拟longhu表数据
INSERT INTO `longhu` (`unique_id`, `ctime`, `detail_data`, `end_date`, `source`, `stock_code`) VALUES
('eastmoney_000001_2026-01-03', '2026-01-03 16:00:00', '{"net_value": 15000000.50, "buy_amount": 50000000, "sell_amount": 35000000}', '2026-01-03', 'eastmoney', '000001'),
('ths_000001_2026-01-03', '2026-01-03 16:05:00', '{"net_value": 15000000.50, "buy_amount": 50000000, "sell_amount": 35000000}', '2026-01-03', 'ths', '000001'),
('eastmoney_000002_2026-01-03', '2026-01-03 16:00:00', '{"net_value": -8000000.25, "buy_amount": 20000000, "sell_amount": 28000000}', '2026-01-03', 'eastmoney', '000002'),
('ths_000002_2026-01-03', '2026-01-03 16:08:00', '{"net_value": -8000000.30, "buy_amount": 20000000, "sell_amount": 28000000}', '2026-01-03', 'ths', '000002');

-- 提示信息
SELECT '数据库初始化完成!' AS message;
SELECT CONCAT('metric_def: ', COUNT(*), ' 条') AS count FROM metric_def
UNION ALL
SELECT CONCAT('metric_source_map: ', COUNT(*), ' 条') FROM metric_source_map
UNION ALL
SELECT CONCAT('quote: ', COUNT(*), ' 条') FROM quote
UNION ALL
SELECT CONCAT('longhu: ', COUNT(*), ' 条') FROM longhu;
