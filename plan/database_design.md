# 数据库设计

## 1 数据库概述

港口设备维护管理信息系统采用 MySQL 作为数据存储引擎，基于 JPA/Hibernate 实现对象-关系映射。数据库设计遵循以下原则：以"设备"为业务核心，围绕设备展开从日常巡检到维修保养再到物料消耗与采购补货的完整生命周期；所有实体继承统一的主键策略；核心业务操作通过数据库事务保证数据一致性；审批行为通过多态表统一审计追踪。

系统共设计 13 张数据表，分别承载用户认证、设备台账、巡检、缺陷、维修、保养计划、物料及物料消耗、采购计划、审批记录等业务功能。

## 2 概念数据模型

```mermaid
erDiagram
    ROLE ||--o{ USER : "1 : N"
    USER ||--o{ INSPECTION : "1 : N"
    USER ||--o{ DEFECT : "1 : N（上报）"
    USER ||--o{ DEFECT : "1 : N（审核）"
    USER ||--o{ DEFECT : "1 : N（维修）"
    USER ||--o{ MAINTENANCE_PLAN : "1 : N（制定）"
    USER ||--o{ MAINTENANCE_PLAN : "1 : N（审核）"
    USER ||--o{ MAINTENANCE_RECORD : "1 : N"
    USER ||--o{ PURCHASE_PLAN : "1 : N（创建）"
    USER ||--o{ PURCHASE_PLAN : "1 : N（审核）"
    USER ||--o{ APPROVAL_RECORD : "1 : N"

    EQUIPMENT_TYPE ||--o{ EQUIPMENT : "1 : N"

    EQUIPMENT ||--o{ INSPECTION : "1 : N"
    EQUIPMENT ||--o{ DEFECT : "1 : N"
    EQUIPMENT ||--o{ MAINTENANCE_PLAN : "1 : N"
    EQUIPMENT ||--o{ MAINTENANCE_RECORD : "1 : N"
    EQUIPMENT ||--o{ MATERIAL_USAGE : "1 : N"
    EQUIPMENT ||--o{ PURCHASE_PLAN : "1 : N"

    INSPECTION ||--o| DEFECT : "0|1 : 0|N（异常上报）"
    MAINTENANCE_PLAN ||--o{ MAINTENANCE_RECORD : "1 : N"
    DEFECT ||--o{ MAINTENANCE_RECORD : "1 : N（缺陷工单来源）"
    MAINTENANCE_RECORD ||--o{ MATERIAL_USAGE : "1 : N"
    PURCHASE_PLAN ||--o{ PURCHASE_PLAN_ITEM : "1 : N"
    MATERIAL ||--o{ PURCHASE_PLAN_ITEM : "1 : N"
    MATERIAL ||--o{ MATERIAL_USAGE : "1 : N"

    USER {
        bigint id PK "主键"
        varchar username UK "登录账号"
        varchar password "密码（BCrypt加密）"
        varchar real_name "真实姓名"
        varchar phone "联系电话"
        bigint role_id FK "角色外键"
        varchar status "账号状态"
        datetime create_time "创建时间"
    }

    ROLE {
        bigint id PK "主键"
        varchar role_name UK "角色名称"
        varchar role_desc "角色描述"
    }

    EQUIPMENT_TYPE {
        bigint id PK "主键"
        varchar name UK "类型名称"
        varchar description "类型描述"
    }

    EQUIPMENT {
        bigint id PK "主键"
        varchar code UK "设备编号"
        varchar name "设备名称"
        bigint type_id FK "设备类型外键"
        varchar model "设备型号"
        varchar manufacturer "制造商"
        varchar location "所在位置"
        varchar status "设备状态"
        date service_date "投运日期"
        date last_maintain_date "上次维护日期"
        date next_maintain_date "下次维护日期"
        int maintain_cycle_weeks "维护周期（周）"
    }

    INSPECTION {
        bigint id PK "主键"
        bigint equip_id FK "被巡检设备"
        bigint inspector_id FK "巡检员"
        datetime inspection_time "巡检时间"
        varchar result "巡检结果"
        varchar remark "备注"
    }

    DEFECT {
        bigint id PK "主键"
        bigint equip_id FK "关联设备"
        bigint inspection_id FK "来源巡检（可选）"
        text defect_desc "缺陷描述"
        varchar severity "严重程度"
        varchar image_url "现场照片路径"
        varchar status "工单状态"
        bigint patrol_user_id FK "上报人"
        bigint review_user_id FK "审核人"
        varchar review_result "审核结果"
        datetime review_time "审核时间"
        bigint repair_user_id FK "维修人"
        datetime report_time "上报时间"
        datetime finish_time "完成时间"
    }

    MAINTENANCE_PLAN {
        bigint id PK "主键"
        varchar plan_no UK "计划编号"
        bigint equip_id FK "关联设备"
        varchar plan_type "计划类型"
        varchar title "计划标题"
        text content "计划内容"
        date start_time "计划开始日期"
        date end_time "计划结束日期"
        varchar plan_status "计划状态"
        bigint creator_id FK "创建人"
        bigint review_user_id FK "审核人"
        varchar review_result "审核结果"
        datetime review_time "审核时间"
        datetime create_time "创建时间"
    }

    MAINTENANCE_RECORD {
        bigint id PK "主键"
        bigint plan_id FK "关联保养计划（可选）"
        bigint defect_id FK "关联缺陷工单（可选）"
        bigint equip_id FK "维修设备"
        varchar record_type "维修类型"
        datetime maintenance_time "维修时间"
        bigint maintenance_user FK "维修人员"
        text maintenance_desc "维修描述"
        varchar result "维修结果"
        datetime create_time "创建时间"
    }

    MATERIAL {
        bigint id PK "主键"
        varchar name "物料名称"
        varchar specification "规格型号"
        varchar unit "计量单位"
        decimal stock "当前库存"
        decimal price "单价"
        varchar status "物料状态"
    }

    MATERIAL_USAGE {
        bigint id PK "主键"
        bigint record_id FK "关联维修记录"
        bigint equip_id FK "消耗设备"
        bigint material_id FK "消耗物料"
        decimal quantity "消耗数量"
        decimal price "消耗单价"
        decimal total "总价"
        varchar usage_type "消耗类型"
        datetime create_time "消耗时间"
    }

    PURCHASE_PLAN {
        bigint id PK "主键"
        varchar plan_no UK "采购计划编号"
        bigint equip_id FK "关联设备"
        varchar title "采购计划标题"
        varchar plan_status "计划状态"
        bigint creator_id FK "创建人"
        bigint review_user_id FK "审核人"
        varchar review_result "审核结果"
        datetime review_time "审核时间"
        datetime create_time "创建时间"
    }

    PURCHASE_PLAN_ITEM {
        bigint id PK "主键"
        bigint purchase_plan_id FK "所属采购计划"
        bigint material_id FK "关联物料"
        varchar item_name "采购品名"
        decimal quantity "采购数量"
        decimal price "采购单价"
        decimal total "采购总价"
    }

    APPROVAL_RECORD {
        bigint id PK "主键"
        varchar business_type "业务类型"
        bigint business_id "业务对象ID"
        bigint approver_id FK "审批人"
        varchar result "审批结果"
        varchar comment "审批意见"
        datetime approve_time "审批时间"
    }
```

## 3 逻辑数据模型

### 3.1 用户表（user）

用户表是系统的认证与授权基础，采用 `username` 唯一约束保证登录账号不重复，密码字段存储 BCrypt 加密后的哈希值。

### 3.2 角色表（role）

角色表实现轻量级 RBAC 权限控制模型，`role_name` 字段唯一约束确保角色名称不冲突。

### 3.3 设备类型表（equipment_type）

设备类型表为设备提供分类维度，同一类型下的设备共享相同的维护参数参考值。

### 3.4 设备表（equipment）

设备表是整个系统的核心实体，系统中所有业务活动——巡检、缺陷、维修、保养、物料消耗——均围绕设备展开。`maintain_cycle_weeks` 字段记录设备的维护周期，系统据此自动推算下次维护日期。

### 3.5 巡检记录表（inspection）

巡检记录表记录每次巡检的执行快照。`inspection_time` 由后端在提交时自动设置为当前时刻，而非由前端传入，这一设计保证了巡检时间数据的真实性与不可篡改性。

### 3.6 缺陷表（defect）

缺陷表记录从巡检异常转化而来的缺陷工单，涵盖从发现、上报、审核、维修到完工的完整生命周期。当缺陷来源为巡检异常时，`inspection_id` 字段与巡检记录建立关联，便于追溯问题根源。

### 3.7 保养计划表（maintenance_plan）

保养计划表记录周期性保养任务的制定与审批过程。`plan_no` 字段由后端自动生成，格式为"BY"+yyyyMMddHHmmss，确保编号全局唯一且不重复。

### 3.8 维修记录表（maintenance_record）

维修记录表是物料消耗的业务载体。维修记录可同时关联保养计划（`plan_id`）或缺陷工单（`defect_id`），但两者至少有一个为空——保养类维修从保养计划出发，缺陷类维修从缺陷工单出发，这保证了维修来源的单一性和可追溯性。

### 3.9 物料表（material）

物料表管理维修保养工作中消耗的各类物资，`stock` 字段实时反映当前库存余额，是库存预警和采购决策的核心数据来源。

### 3.10 物料消耗明细表（material_usage）

物料消耗明细表记录维修过程中的每一笔物料消耗，是连接维修记录与物料台账的中间表。消耗操作与物料表库存更新在同一事务中完成，保证账实一致。

### 3.11 采购计划表（purchase_plan）

采购计划表管理物料采购申请，初始状态为"待审批"。`plan_no` 字段格式为"CG"+yyyyMMddHHmmss。审核通过后，系统自动触发入库操作，将采购数量累加至对应物料的库存。

### 3.12 采购计划明细表（purchase_plan_item）

采购计划明细表记录采购清单中每种物料的具体采购信息。当关联物料（`material_id`）时，入库操作可直接更新该物料的库存；未关联物料时（如临时采购新品种），通过 `item_name` 字段记录品名。

### 3.13 审批记录表（approval_record）

审批记录表采用多态（polymorphic）设计，通过 `business_type` 和 `business_id` 两个字段灵活关联缺陷审核、保养计划审批、采购计划审批三类审批行为，无需为每类审批单独建表。这种设计既减少了表的数量，又保留了完整的审批审计链。

## 4 数据库完整性约束

**主键策略**：所有实体继承 `BaseEntity`，统一采用 `BIGINT AUTO_INCREMENT` 主键，MySQL 数据库层自动维护唯一性。

**外键约束**：关联实体通过 JPA 的 `@ManyToOne` 注解在 ORM 层声明外键关系。查询时采用懒加载（`FetchType.LAZY`），避免大联表查询带来的性能开销；在需要预加载关联实体的场景（如物料消耗明细查询），通过 JPA 的 `@EntityGraph` 注解在 Repository 层统一指定加载策略，消除 N+1 查询问题。

**唯一性约束**：`user.username`、`role.role_name`、`equipment.code`、`maintenance_plan.plan_no`、`purchase_plan.plan_no` 等业务标识字段设置唯一约束，防止重复数据产生。

**非空约束**：关键业务字段（如设备编号、设备名称、巡检时间、维修类型、物料名称、审批结果等）设置为 `NOT NULL`，配合后端参数归一化逻辑，确保数据质量。

**事务一致性**：物料消耗出库（库存扣减 + 消耗明细写入）和采购审批自动入库（采购数量累加至库存）两个核心操作均在同一 `@Transactional` 事务上下文中完成，要么同时成功，要么同时回滚，杜绝库存数据的不一致。

## 5 数据表汇总

| 序号 | 表名（英文） | 表名（中文） | 主要外键 | 说明 |
|------|-------------|-------------|----------|------|
| 1 | user | 用户 | role_id | 系统操作用户 |
| 2 | role | 角色 | — | 权限角色定义 |
| 3 | equipment_type | 设备类型 | — | 设备分类 |
| 4 | equipment | 设备 | type_id | 核心业务实体 |
| 5 | inspection | 巡检记录 | equip_id, inspector_id | 巡检执行记录 |
| 6 | defect | 缺陷 | equip_id, inspection_id, patrol_user_id, review_user_id, repair_user_id | 缺陷工单全生命周期 |
| 7 | maintenance_plan | 保养计划 | equip_id, creator_id, review_user_id | 周期性保养任务 |
| 8 | maintenance_record | 维修记录 | plan_id, defect_id, equip_id, maintenance_user | 维修/保养执行记录 |
| 9 | material | 物料 | — | 物料台账与库存 |
| 10 | material_usage | 物料消耗 | record_id, equip_id, material_id | 物料消耗明细 |
| 11 | purchase_plan | 采购计划 | equip_id, creator_id, review_user_id | 物料采购申请 |
| 12 | purchase_plan_item | 采购明细 | purchase_plan_id, material_id | 采购清单项目 |
| 13 | approval_record | 审批记录 | approver_id | 多态审批审计链 |

全系统共 13 张业务表，涵盖从设备台账到巡检-缺陷-维修-保养-物料采购的完整数据模型，为上层业务逻辑提供了坚实的底层数据支撑。