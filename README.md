# 指标路由系统 (Metric Routing System)

> 基于指标路由的动态竞品对比系统：用数据库配置替代硬编码 SQL，通过策略模式生成动态 SQL，并可选执行查询。

## 目录

- [1. 项目要解决什么问题](#1-项目要解决什么问题)
- [2. 一张图看懂整体关系](#2-一张图看懂整体关系)
- [3. 请求执行全链路（时序图）](#3-请求执行全链路时序图)
- [4. 数据模型（ER 图 + 配置解释）](#4-数据模型er-图--配置解释)
- [5. 项目结构](#5-项目结构)
- [6. 快速开始](#6-快速开始)
- [7. API 说明](#7-api-说明)
- [8. 逐文件/逐类说明（核心）](#8-逐文件逐类说明核心)
- [9. 扩展指南](#9-扩展指南)
- [10. 技术栈与依赖](#10-技术栈与依赖)

---

## 1. 项目要解决什么问题

这个系统的核心诉求是：

- 以前：每个指标、每个来源、每种对比方式都要手写/复制一大段 SQL，维护困难。
- 现在：把“指标是什么 / 去哪张表取 / 从 JSON 哪个路径取 / 股票代码与时间如何转换”都放到数据库配置表里；代码只负责根据配置拼出 SQL。

对比维度（AnalysisType）：

- **准确性（ACCURACY）**：比较各来源的数值是否在阈值内一致（$|v_1-v_2| \le threshold$）。
- **全面性（COMPLETENESS）**：比较各来源的数据量（记录数）与字段覆盖（JSON 长度统计）。
- **时效性（TIMELINESS）**：比较各来源数据抓取/更新时间差（秒级）。

---

## 2. 一张图看懂整体关系

### 2.1 组件依赖图（Mermaid）

```mermaid
flowchart TB
  subgraph Controller
    AC[AnalysisController]
    HC[HealthController]
  end

  subgraph Service
    AS[AnalysisService]
  end

  subgraph Builder
    SBS[SqlBuilderService]
    SBI[SqlBuildStrategy]
    BSB[BaseSqlBuilder]
    ACC[AccuracySqlStrategy]
    COM[CompletenessSqlStrategy]
    TIM[TimelinessSqlStrategy]
  end

  subgraph Repository
    MDR[MetricDefRepository]
    MSMR[MetricSourceMapRepository]
    ATR[AnalysisTaskRepository]
  end

  subgraph Entity
    MD[MetricDef]
    MSM[MetricSourceMap]
    AT[AnalysisTask]
  end

  DB[(MySQL: umr_demo)]

  AC --> AS
  HC --> AC

  AS --> SBS
  AS --> ATR
  AS --> DB

  SBS --> MDR
  SBS --> MSMR
  SBS --> SBI

  ACC -- implements --> SBI
  COM -- implements --> SBI
  TIM -- implements --> SBI

  ACC -- extends --> BSB
  COM -- extends --> BSB
  TIM -- extends --> BSB

  MDR --> DB
  MSMR --> DB
  ATR --> DB

  MD --> DB
  MSM --> DB
  AT --> DB
```

### 2.2 “配置驱动”的关键点

- `metric_def`：定义“我们要对比什么”（阈值、数据类型、支持哪些分析类型）。
- `metric_source_map`：定义“每个来源去哪里取”（表名、JSON 路径、代码/时间转换规则）。
- 策略类只负责“怎么拼 SQL”，不写死任何来源字段差异。

---

## 3. 请求执行全链路（时序图）

以 `POST /api/analysis/execute` 为例：

```mermaid
sequenceDiagram
  participant U as User/Client
  participant C as AnalysisController
  participant S as AnalysisService
  participant B as SqlBuilderService
  participant R1 as MetricDefRepository
  participant R2 as MetricSourceMapRepository
  participant STR as Strategy(Accuracy/Completeness/Timeliness)
  participant DB as MySQL

  U->>C: POST /api/analysis/execute (metricCode, analysisType, sources...)
  C->>S: analyze(SqlBuildRequest)
  S->>DB: INSERT analysis_task(status=RUNNING)
  S->>B: build(request)
  B->>R1: findActiveByCode(metricCode)
  R1->>DB: SELECT metric_def
  B->>R2: findByMetricCodeAndSources(metricCode, sources)
  R2->>DB: SELECT metric_source_map
  B->>STR: strategy.build(request, metricDef, sourceMaps)
  STR-->>B: SqlBuildResult(sql)
  B-->>S: SqlBuildResult
  S->>DB: queryForList(sql)
  DB-->>S: rows
  S->>DB: UPDATE analysis_task(status=SUCCESS, summary...)
  S-->>C: {success, sql, data, summary}
  C-->>U: JSON response
```

> `POST /api/analysis/generate-sql` 走同样链路，只是不执行 `jdbcTemplate.queryForList`。

---

## 4. 数据模型（ER 图 + 配置解释）

### 4.1 ER 图（Mermaid）

```mermaid
erDiagram
  METRIC_DEF {
    varchar metric_code PK
    varchar metric_name
    varchar metric_desc
    varchar data_type
    decimal threshold
    varchar analysis_types
    tinyint status
    timestamp created_at
    timestamp updated_at
  }

  METRIC_SOURCE_MAP {
    int id PK
    varchar metric_code
    varchar source_code
    varchar source_name
    varchar table_name
    varchar field_path
    varchar code_transform
    varchar time_transform
    varchar filter_condition
    int priority
    tinyint status
    timestamp created_at
    timestamp updated_at
  }

  ANALYSIS_TASK {
    bigint id PK
    varchar task_name
    varchar metric_code
    varchar analysis_type
    varchar sources
    text generated_sql
    varchar status
    text result_summary
    text error_message
    timestamp start_time
    timestamp end_time
    timestamp created_at
  }

  METRIC_DEF ||--o{ METRIC_SOURCE_MAP : "metric_code"
  METRIC_DEF ||--o{ ANALYSIS_TASK : "metric_code"
```

### 4.2 配置字段怎么参与 SQL 生成

- `metric_def.threshold`：准确性对比用的容忍阈值。
- `metric_def.data_type`：决定 `JSON_EXTRACT` 后 cast 的类型（decimal/integer/string）。
- `metric_def.analysis_types`：控制指标支持哪些策略（`SqlBuilderService` 会校验）。

- `metric_source_map.table_name`：数据在哪张表（如 `quote`、`longhu`）。
- `metric_source_map.field_path`：JSON 路径（如 `$.high`）。特殊值 `*` 表示整表统计（用于全面性）。
- `metric_source_map.code_transform`：股票代码统一表达式（如 `REPLACE(stock_code, "/", ".")`）。
- `metric_source_map.time_transform`：时间字段统一表达式（如 `CONVERT_TZ(ctime, ... )`）。

---

## 5. 项目结构

```text
UMR_demo/
├── pom.xml
├── README.md
└── src/
    └── main/
        ├── java/com/ths/umr/
        │   ├── MetricRoutingApplication.java
        │   ├── builder/
        │   │   ├── BaseSqlBuilder.java
        │   │   ├── SqlBuildStrategy.java
        │   │   ├── SqlBuilderService.java
        │   │   └── strategy/
        │   │       ├── AccuracySqlStrategy.java
        │   │       ├── CompletenessSqlStrategy.java
        │   │       └── TimelinessSqlStrategy.java
        │   ├── controller/
        │   │   ├── AnalysisController.java
        │   │   └── HealthController.java
        │   ├── dto/
        │   │   ├── SqlBuildRequest.java
        │   │   └── SqlBuildResult.java
        │   ├── entity/
        │   │   ├── AnalysisTask.java
        │   │   ├── MetricDef.java
        │   │   └── MetricSourceMap.java
        │   ├── enums/
        │   │   └── AnalysisType.java
        │   ├── repository/
        │   │   ├── AnalysisTaskRepository.java
        │   │   ├── MetricDefRepository.java
        │   │   └── MetricSourceMapRepository.java
        │   └── service/
        │       └── AnalysisService.java
        └── resources/
            ├── application.yml
            └── db/init.sql
```

---

## 6. 快速开始

### 6.1 初始化数据库

```bash
mysql -u root -p < src/main/resources/db/init.sql
```

### 6.2 修改数据库连接

编辑 `src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/umr_demo?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false
    username: root
    password: 你的密码
```

### 6.3 启动

```bash
mvn spring-boot:run
```

访问：`http://localhost:8080/`（会显示接口清单）

---

## 7. API 说明

### 7.1 仅生成 SQL（不执行）

```http
POST /api/analysis/generate-sql
Content-Type: application/json

{
  "metricCode": "price_high",
  "analysisType": "ACCURACY",
  "sources": ["nasdaq", "ainvest", "yahoo"],
  "dateRange": "LATEST",
  "days": 10,
  "onlyDiff": false
}
```

### 7.2 执行分析（生成 SQL + 执行查询 + 记录任务）

```http
POST /api/analysis/execute
Content-Type: application/json

{
  "metricCode": "price_high",
  "analysisType": "ACCURACY",
  "sources": ["nasdaq", "ainvest", "yahoo"],
  "dateRange": "LATEST",
  "days": 10,
  "onlyDiff": false
}
```

### 7.3 其他接口

- `GET /api/analysis/metrics`：获取指标列表（来自 `metric_def`）。
- `GET /api/analysis/metrics/{metricCode}/sources`：获取该指标支持的数据源列表（来自 `metric_source_map`）。
- `GET /api/analysis/types`：获取三种分析类型。
- 快捷接口：
  - `GET /api/analysis/accuracy?metric=...&sources=s1,s2`
  - `GET /api/analysis/completeness?metric=...&sources=s1,s2&days=10`
  - `GET /api/analysis/timeliness?metric=...&sources=s1,s2`

---

## 8. 逐文件/逐类说明（核心）

> 这一节按“入口 → 接口层 → 业务层 → 构建层 → 数据层”的顺序，逐个文件说明它在整个系统里做什么、依赖谁、输出什么。

### 8.1 启动入口

#### `MetricRoutingApplication.java`

- 职责：Spring Boot 启动类。
- 关键点：`@SpringBootApplication` 触发组件扫描，保证 Controller/Service/Repository/Strategy 都能被注入。

---

### 8.2 Controller 层（HTTP 接口）

#### `controller/HealthController.java`

- 职责：健康检查与首页接口。
- 提供：
  - `GET /`：返回项目基本信息 + 常用端点列表（用于快速验证服务是否启动）。
  - `GET /health`：返回 `{status: UP}`（便于探活）。

#### `controller/AnalysisController.java`

- 职责：分析相关 API 的入口，将请求体转换成 `SqlBuildRequest`，交给 `AnalysisService`。
- 主要接口：
  - `POST /api/analysis/generate-sql`：仅生成 SQL。
  - `POST /api/analysis/execute`：生成 SQL 并执行查询，返回数据与摘要。
  - `GET /api/analysis/metrics`：指标列表。
  - `GET /api/analysis/metrics/{metricCode}/sources`：指标可用来源。
  - `GET /api/analysis/types`：分析类型列表。
- 重要细节：
  - Controller 入参里 `analysisType` 是字符串（如 `ACCURACY`），会通过 `AnalysisType.fromCode()` 转为枚举。
  - 默认值：`dateRange=LATEST`、`days=10`。
  - `AnalysisRequest` 是一个内嵌 DTO，仅用于 Controller 接收 JSON 请求体。

---

### 8.3 Service 层（业务编排 + 任务记录 + 可选执行）

#### `service/AnalysisService.java`

- 职责：

  1. 创建 `analysis_task` 任务记录（RUNNING）；
  2. 调用 `SqlBuilderService` 生成 SQL；
  3. 使用 `JdbcTemplate` 执行 SQL（仅 `analyze`）；
  4. 生成摘要并更新任务记录（SUCCESS/FAILED）；
  5. 组装 Controller 返回的响应 JSON。

- 关键依赖：

  - `SqlBuilderService`：生成 SQL。
  - `AnalysisTaskRepository`：保存任务记录。
  - `JdbcTemplate`：执行动态 SQL 并返回 `List<Map<String,Object>>`。

- 关键方法：
  - `analyze(SqlBuildRequest)`：端到端执行。
  - `generateSql(SqlBuildRequest)`：只生成 SQL。
  - `generateSummary(AnalysisType, data)`：根据类型生成摘要，目前对 ACCURACY 做了“一致率”统计。

---

### 8.4 Builder 层（核心：配置驱动 + 策略模式）

#### `builder/SqlBuildStrategy.java`

- 职责：定义“一个策略应该长什么样”。
- 核心方法：
  - `AnalysisType getSupportedType()`：声明支持的分析类型。
  - `SqlBuildResult build(request, metricDef, sourceMaps)`：生成 SQL。
- 默认方法：`supports(request)`：用于判断策略是否能处理该请求。

#### `builder/BaseSqlBuilder.java`

- 职责：策略公共工具类，负责生成可复用的 SQL 片段。
- 典型能力：
  - `buildDateFilter(dateRange, days, table)`：
    - `LATEST`：选取近 N 天内的最大 `end_date`。
    - 否则：返回 `DATE_SUB(CURDATE(), INTERVAL N DAY)`（当前实现偏“近 N 天”，具体用法由策略决定）。
  - `buildSourceFilter(sourceMaps)`：拼 `IN ('a','b')` 的来源列表（来自配置表，而不是请求体）。
  - `buildStockCodeCase(sourceMaps)`：按来源拼 `CASE WHEN ... THEN <code_transform> ELSE stock_code END`。
  - `buildJsonExtractCase(sourceMaps, dataType)`：按来源拼 `CASE WHEN ... THEN JSON_EXTRACT(...) END`，并按数据类型做 `CAST/ROUND`。
  - `compressSql(sql)`：将 SQL 压缩为单行（便于传输、日志）。

#### `builder/SqlBuilderService.java`（路由中心）

- 职责：把“请求”路由到正确的策略，并提供必要的元数据（指标定义 + 来源映射）。
- 主要步骤：

  1. `validateRequest()`：校验 `metricCode / analysisType / sources`。
  2. `MetricDefRepository.findActiveByCode()`：获取启用的指标定义。
  3. `metricDef.supportsAnalysisType()`：校验该指标是否支持该分析类型。
  4. `MetricSourceMapRepository.findByMetricCodeAndSources()`：获取参与对比的来源映射。
  5. `strategyMap.get(analysisTypeCode)`：拿到对应策略。
  6. `strategy.build(...)`：生成 SQL。

- 初始化：`@PostConstruct init()` 会把 Spring 注入的所有策略注册进 `strategyMap`。

---

### 8.5 Strategy 层（按分析类型生成 SQL）

#### `builder/strategy/AccuracySqlStrategy.java`（准确性）

- 职责：生成“数值一致性对比”SQL。
- 关键思想：
  - 先把同一 `stock_code + end_date` 下不同来源的 `val` 行转列（`MAX(CASE WHEN source=... THEN val END)`）。
  - 再生成两两对比列（`ABS(v1 - v2) <= threshold`）。
  - 最后生成总体 `check_status`：任意一对来源满足阈值即认为一致（当前实现是 OR 逻辑）。
- 输入：
  - `metricDef.threshold`：阈值。
  - `metric_source_map.field_path`：从 `detail_data` 中取值。
  - `metric_source_map.code_transform`：统一股票代码。
  - `request.onlyDiff=true`：追加 `WHERE check_status = 0` 只返回差异。

#### `builder/strategy/CompletenessSqlStrategy.java`（全面性）

- 职责：生成“数据覆盖度/数据量”SQL。
- 核心指标：
  - `record_count = COUNT(*)`：每天每来源数据条数。
  - `detail_data_count = SUM(JSON_LENGTH(detail_data))`：每天每来源 JSON 字段总量（粗略衡量字段覆盖）。
- 输出：按 `end_date` 行转列输出每个来源的 `xxx_record_count` 与 `xxx_detail_count`。

#### `builder/strategy/TimelinessSqlStrategy.java`（时效性）

- 职责：生成“更新时间差”SQL。
- 关键思想：
  - 每个来源先生成 `xxx_time = MAX(CASE WHEN source=... THEN <time_expr> END)`。
  - 再以第一个来源为基准计算差：`TIMESTAMPDIFF(SECOND, baseTime, otherTime)`。
  - 只对比最新的 `end_date`（通过子查询取 `MAX(end_date)`）。
- 输入：
  - `metric_source_map.time_transform` 可对不同来源时间字段进行转换。

---

### 8.6 DTO 层（请求/返回模型）

#### `dto/SqlBuildRequest.java`

- 职责：统一承载“生成 SQL 需要的所有参数”。
- 字段：`metricCode / analysisType / sources / dateRange / days / onlyDiff / stockCodes(预留)`。
- 工厂方法：
  - `accuracy(metricCode, sources)`
  - `completeness(metricCode, sources)`
  - `timeliness(metricCode, sources)`

#### `dto/SqlBuildResult.java`

- 职责：承载 SQL 生成结果（成功/失败 + SQL + 元信息）。
- 关键字段：
  - `sql`：压缩 SQL（用于执行与传输）。
  - `formattedSql`：格式化 SQL（用于展示/调试）。
  - `errorMessage`：失败原因。
  - `withMeta(...)`：补充 `analysisType / metricCode / tableName / sourceCount`。

---

### 8.7 Enum 层

#### `enums/AnalysisType.java`

- 职责：定义并约束三种分析类型。
- `fromCode(String)`：把字符串（如 `ACCURACY`）转成枚举，Controller 会使用它。

---

### 8.8 Entity 层（JPA 映射数据库表）

#### `entity/MetricDef.java`

- 对应表：`metric_def`
- 职责：定义指标元信息（阈值、数据类型、支持的分析类型等）。
- 关键方法：
  - `getAnalysisTypeList()`：把 `analysis_types` 拆成列表。
  - `supportsAnalysisType(type)`：判断指标是否支持该分析类型。

#### `entity/MetricSourceMap.java`

- 对应表：`metric_source_map`
- 职责：定义“某指标 + 某来源”的取数规则（表名、JSON 路径、转换表达式等）。
- 关键方法：
  - `isWholeTaleStat()`：`field_path='*'` 表示整表统计（用于全面性）。
  - `getStockCodeExpression()` / `getTimeExpression()`：获取用于拼 SQL 的表达式（若未配置则回退默认字段）。

#### `entity/AnalysisTask.java`

- 对应表：`analysis_task`
- 职责：记录每次分析执行过程与结果。
- 关键方法：
  - `markRunning()` / `markSuccess(summary)` / `markFailed(error)`：更新状态与时间戳。

---

### 8.9 Repository 层（数据库访问）

#### `repository/MetricDefRepository.java`

- 职责：查询指标定义。
- 关键方法：
  - `findActiveByCode(metricCode)`：查启用指标。
  - `findAllActive()`：查全部启用指标。
  - `findByAnalysisType(analysisType)`：按支持类型筛选。

#### `repository/MetricSourceMapRepository.java`

- 职责：查询来源映射。
- 关键方法：
  - `findByMetricCodeAndSources(metricCode, sources)`：查指定指标、指定来源的映射（按 priority 降序）。
  - `findSourceCodesByMetricCode(metricCode)`：查该指标启用的所有来源 code。

#### `repository/AnalysisTaskRepository.java`

- 职责：查询/保存分析任务。
- 关键方法：
  - `findByStatusOrderByCreatedAtDesc(status)`：按状态查。
  - `findRecentTasks(since)`：查最近任务。

---

### 8.10 配置与脚本

#### `src/main/resources/application.yml`

- 职责：Spring Boot 配置。
- 关键配置：
  - `spring.datasource.*`：MySQL 连接。
  - `spring.jpa.*`：JPA 行为（本项目 `ddl-auto: none`，不自动建表）。
  - `logging.level.*`：日志级别。

#### `src/main/resources/db/init.sql`

- 职责：初始化数据库与示例数据。
- 内容：
  - 创建库 `umr_demo`
  - 创建表 `metric_def / metric_source_map / analysis_task / quote / longhu`
  - 插入示例指标与来源映射
  - 插入示例数据（用于准确性/时效性演示）

---

## 9. 扩展指南

### 9.1 新增竞品源（不改代码）

只需在 `metric_source_map` 插入一条配置：

```sql
INSERT INTO metric_source_map (metric_code, source_code, source_name, table_name, field_path, code_transform, time_transform, priority)
VALUES ('price_high', 'webull', 'Webull', 'quote', '$.high', NULL, NULL, 60);
```

### 9.2 新增指标（不改代码）

1. `metric_def` 增加指标定义（阈值/数据类型/支持类型）。
2. `metric_source_map` 为每个来源补全表名与 JSON 路径。

### 9.3 新增分析类型（需要改代码）

1. 在 `AnalysisType` 增加一个 enum 值。
2. 新增一个策略类 `XxxSqlStrategy implements SqlBuildStrategy`，并用 `@Component` 标注。
3. 不需要改 `SqlBuilderService`：启动时会自动注册策略。

---

## 10. 技术栈与依赖

- JDK 8
- Spring Boot 2.7.x
- MySQL 8.0（用到了 JSON 函数如 `JSON_EXTRACT/JSON_LENGTH`）
- Spring Data JPA
- Lombok（简化 DTO/Entity 的 getter/setter）
- FastJSON（任务记录中保存 sources/summary 的 JSON 字符串）

`pom.xml` 主要依赖：

- `spring-boot-starter-web`
- `spring-boot-starter-data-jpa`
- `mysql-connector-java`
- `fastjson`
- `commons-lang3`
