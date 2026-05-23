# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目概述

PortMaint 是一个港口设备维护管理信息系统，后端基于 Spring Boot + JPA + MySQL 构建，面向微信小程序客户端提供 RESTful API。系统围绕"设备"这一核心资产，串联起巡检、维修、保养、审核、物料五大业务模块。

技术栈：
- Spring Boot 4.0.3，JDK 21
- Spring Data JPA（Hibernate），数据库使用 MySQL（H2 用于开发）
- Spring Security + JWT 无状态认证
- Maven 项目管理
- 微信小程序前端，通过 `/api` 下的 REST 接口交互

## 常用命令

```bash
# 启动项目（开发阶段使用 H2 内存数据库）
./mvnw spring-boot:run

# 打包
./mvnw package

# 清理
./mvnw clean

# 仅编译
./mvnw compile
```

配置文件位于 `src/main/resources/application.yml`。当前连接的是本地 MySQL（端口3306，数据库名 port），开发阶段可切换至 H2 内存数据库。

## 系统架构

后端遵循经典的三层分层架构：Controller（表现层）→ Service（业务层）→ Repository（数据访问层）。所有业务实体继承 `BaseEntity`，提供统一主键。

```
src/main/java/com/demo/portmaint/
├── controller/       # REST 接口入口
├── service/         # 业务逻辑层
├── repository/      # JPA 数据访问层
├── model/           # JPA 实体类
├── dto/             # 数据传输对象（请求/响应）
├── config/          # 配置类（Security、CORS）
└── util/            # JWT 工具类
```

认证层由 `JwtAuthenticationFilter` + `JwtTokenProvider` 构成，所有 `/api` 下的业务接口（除登录外）均需携带 JWT 令牌。

## 业务模块速览

### 物料管理模块（核心模块）

物料模块是整个系统中最"接地气"的部分——它管理的，就是那些维修工人真正会用到的实实在在的东西：润滑油、滤芯、螺栓、皮带……系统记录每种物料的库存、在维修时消耗物料并自动扣减库存、库存不足时发起采购计划、经审批通过后自动入库。整个模块围绕一个核心目标：**账实一致**。

模块涉及以下实体：
- **Material** — 物料基础信息（名称、规格、单位、当前库存、单价、状态）
- **MaterialUsage** — 物料消耗明细（关联维修记录、设备、物料、消耗数量、单价、总价、消耗类型：维修消耗/保养消耗）
- **PurchasePlan** — 采购计划（编号、设备、标题、状态、创建人、审核人）
- **PurchasePlanItem** — 采购计划明细（关联物料、品名、数量、单价、总价）

关键流程如下：

```
┌──────────────┐    ┌──────────────┐    ┌──────────────┐
│   物料台账    │←───│   维修登记    │←───│  缺陷上报    │
│  库存实时     │    │  消耗明细     │    │  巡检异常     │
└──────┬───────┘    └──────┬───────┘    └──────────────┘
       │                   │
       │ 自动扣减           │ 自动扣减
       ↓                   ↓
┌──────────────┐    ┌──────────────┐
│   库存不足    │    │  维修记录     │
│  预警提示     │    │  完成维修     │
└──────┬───────┘    └──────────────┘
       │
       ↓
┌──────────────┐    ┌──────────────┐    ┌──────────────┐
│  发起采购    │→──→│  审批通过    │→──→│  自动入库    │
│  填写清单    │    │  管理员审核   │    │  库存增加    │
└──────────────┘    └──────────────┘    └──────┬───────┘
                                               │
                                               ↓
                                        ┌──────────────┐
                                        │  库存恢复     │
                                        │  账实一致     │
                                        └──────────────┘
```

核心实现类：
- `MaterialController` — 提供物料列表查询、消耗明细查询、采购计划列表查询与新建接口
- `MaterialService` — 承载物料检索、采购计划创建等业务逻辑，定义了所有状态值的归一化映射
- `AuditService` — 采购计划审核通过时调用 `applyPurchaseStockIn` 方法自动执行入库，将每种物料的库存加上对应采购数量
- `MaterialStatsService` — 提供物料消耗统计（按消耗类型分布、按物料排名、按设备排名、近六月月度成本趋势）
- `MaterialUsageRepository` — 使用 `@EntityGraph` 预加载 record、equipment、material 关联实体，避免 N+1 查询

关键 API：
- `GET /api/materials?keyword=` — 物料列表，支持按名称/规格/单位/状态模糊搜索
- `GET /api/material-usage?keyword=` — 物料消耗明细，支持多维过滤
- `GET /api/purchase-plans?keyword=` — 采购计划列表（包含明细摘要，前三条物料名称+等）
- `POST /api/purchase-plans` — 新建采购计划，编号自动生成（格式：`CG`+yyyyMMddHHmmss），初始状态为"待审批"
- `GET /api/purchase-plans/audits?planStatus=` — 采购计划审核列表
- `POST /api/purchase-plans/{id}/review` — 审核采购计划，通过时触发自动入库

### 巡检模块（PatrolController + PatrolService）

巡检员登录后看到的是当日工作仪表盘——今日巡检了几台设备、发现了几个异常、还有几个缺陷待审核。提交巡检记录时，系统自动打上时间戳（而非由用户输入），保证了数据的真实性。巡检结果为"异常"时，自动导向缺陷上报流程。

- 入口：`PatrolController`（路径 `/api/mini/patrol/*`）
- 关键逻辑：巡检时间自动设置（`LocalDateTime.now()`），巡检结果归一化处理（中英文兼容），缺陷上报时支持上传现场照片

### 维修模块（RepairController + RepairService）

维修员从缺陷工单或保养计划中领取任务，提交维修记录时关联物料消耗。系统在此处做了两件关键的事：自动扣减物料库存、自动更新缺陷状态。维修类型为"保养"时还会更新设备的维护周期。

- 入口：`RepairController`（路径 `/api/mini/repair/*`）
- 关键逻辑：物料库存充足性校验 → 库存扣减 + MaterialUsage 保存 → 缺陷状态联动 → 设备周期自动更新，均在同一业务操作中完成

### 审核模块（AuditController + AuditService）

审核模块是系统的"交通枢纽"，对缺陷、保养计划、采购计划三类对象提供统一的审批能力。审核决策（通过/驳回）直接决定对象的流转方向。采购计划审核通过时，会触发自动入库——遍历计划明细中的每种物料，将当前库存数量加上采购数量，消除了手工录入库存的环节。

- 入口：`AuditController`（路径 `/api/defects/audits` 等）
- 关键逻辑：每次审核生成一条 `ApprovalRecord` 记录，存储审核人、时间、结果与意见，确保审核行为可追溯

### 管理模块（ManagementController + ManagementService）

管理模块提供设备、保养计划、维修记录、巡检记录、缺陷、用户等核心实体的列表查询与部分更新操作。管理员通过这些接口完成日常管理性工作。

### 看板模块（DashboardController + DashboardService / StatsService）

面向不同角色提供差异化的数据视图。管理员看板聚合全系统的运营指标，巡检员/维修员看板分别展示各自角色的待办任务与工作进展。统计模块提供维修与缺陷两个维度的数据分析报表，包括月度趋势、分布统计与排名数据。

## 数据层约定

- 所有 Repository 继承 `JpaRepository`，支持基本 CRUD 和分页
- 复杂查询使用 `@Query` 注解手写 JPQL 或 `@EntityGraph` 预加载关联数据
- 查询结果统一在 Service 层转换为 DTO 返回，避免在 Controller 层处理业务逻辑
- 状态字段使用业务词汇（"待审核"、"已通过"、"维修中"），不在前端暴露内部编码

## 参数归一化

系统对用户输入的字符串参数进行统一归一化处理，能够兼容中文、英文与多种表达形式。关键的归一化场景：
- 巡检结果：`normal`/`Normal`/`正常` → `正常`；`abnormal`/`异常` → `异常`
- 严重程度：`low`/`Low`/`低` → `低`（同理中、高）
- 审核结果：`approved`/`通过`/`已审批`/`已通过` → `通过`；`rejected`/`驳回`/`已驳回` → `驳回`
- 采购计划状态：`pending`/`待审批` → `待审批`；`approved` → `已通过`；`rejected` → `已驳回`
- 消耗类型：`maintenance`/`维修消耗` → `维修消耗`；`routine`/`保养消耗` → `保养消耗`

这种设计使得前端提交数据时无需严格匹配后端期望的格式，降低了联调复杂度，同时在后端保持了数据存储格式的一致性。