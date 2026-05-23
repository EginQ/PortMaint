# 第5章 系统总体设计

系统设计是连接需求分析与系统实现的关键桥梁。本章在第4章需求分析的基础上，从架构、模块、数据库、接口四个维度对PortMaint系统进行总体设计，明确系统的整体框架与技术实现方案，为后续的详细设计与编码实现奠定基础。

## 5.1 系统架构设计

### 5.1.1 总体架构

PortMaint系统采用经典的B/S架构（Browser/Server，浏览器/服务器架构），用户在微信小程序客户端发起请求，由部署在服务器端的后台系统处理业务逻辑并返回结果。相比传统的C/S架构，B/S架构无需在客户端安装专用软件，用户通过浏览器或小程序即可随时随地访问系统，显著降低了客户端的维护成本，同时使得系统升级与功能迭代集中在服务器端完成，对用户端完全透明。

在服务器端，后台系统遵循经典的三层分层架构模式，自上而下依次为表现层（Controller）、业务层（Service）和数据层（Repository）。表现层负责接收客户端的HTTP请求并返回响应数据，不包含任何业务逻辑；业务层承载全部核心业务规则与处理逻辑，是系统的核心所在；数据层通过JPA ORM框架与底层数据库进行交互，完成数据的持久化操作。三层之间通过定义清晰的接口进行通信，上层依赖下层，下层对上层保持透明，从而实现关注点分离与职责单一的目标。

```mermaid
flowchart TB
    subgraph Client["微信小程序客户端"]
        W["微信小程序前端"]
    end

    subgraph Backend["PortMaint 后台系统"]
        direction TB

        subgraph Presentation["表现层 Controller"]
            C1["AuthController"]
            C2["PatrolController"]
            C3["RepairController"]
            C4["DashboardController"]
            C5["StatsController"]
            C6["ManagementController"]
            C7["AuditController"]
            C8["EquipmentController"]
            C9["MaterialController"]
        end

        subgraph Business["业务层 Service"]
            S1["AuthService"]
            S2["PatrolService"]
            S3["RepairService"]
            S4["DashboardService"]
            S5["StatsService"]
            S6["EquipmentService"]
            S7["AuditService"]
            S8["MaterialService"]
            S9["FileStorageService"]
        end

        subgraph Data["数据层 Repository"]
            R1["InspectionRepository"]
            R2["DefectRepository"]
            R3["EquipmentRepository"]
            R4["MaintenanceRecordRepository"]
            R5["MaintenancePlanRepository"]
            R6["MaterialRepository"]
            R7["UserAccountRepository"]
            R8["...其他Repository"]
        end
    end

    subgraph DB["H2 数据库"]
        DB1["关系型数据表"]
    end

    W -->|"HTTPS/REST"| C1
    W -->|"HTTPS/REST"| C2
    W -->|"HTTPS/REST"| C3
    W -->|"HTTPS/REST"| C4
    W -->|"HTTPS/REST"| C5
    W -->|"HTTPS/REST"| C6
    W -->|"HTTPS/REST"| C7
    W -->|"HTTPS/REST"| C8
    W -->|"HTTPS/REST"| C9

    C1 --> S1
    C2 --> S2
    C3 --> S3
    C4 --> S4
    C5 --> S5
    C6 --> S6
    C7 --> S7
    C8 --> S6
    C9 --> S8

    S2 --> S9
    S9 -->|"文件存储"| FS["文件系统<br/>/uploads"]

    S1 --> R1
    S2 --> R1
    S2 --> R2
    S2 --> R3
    S3 --> R3
    S3 --> R4
F
    ER1 -.->|"关联查询<br/>设备+类型"| Q["findWithTypeById"]
    ER1 -.->|"全量查询<br/>排序反转"| Q2["findAll<br/>按ID倒序"]
```

设备实体的设计围绕设备全生命周期管理展开。每台设备在系统中拥有唯一编号（code），作为跨模块引用的核心标识。设备信息包含静态属性（名称、型号、生产厂家、安装位置）与动态状态（当前运行状态、下次保养日期、维护周期）两大类。静态属性在设备入库时确定后变更频率较低，动态状态则随着日常巡检、维修与保养工作的开展而持续更新。

模块中通过JPA的关联查询机制，在查询设备详情时一次性加载设备类型信息，避免N+1查询问题。当其他业务模块需要查询设备详情时（如巡检员提交巡检记录时选择设备），通过EquipmentRepository提供的findWithTypeById方法获取完整的设备信息，包括设备类型名称、生产厂家、型号等关联数据。

设备状态字段在系统中具有重要的业务控制作用。设备状态为"故障"或"停机"时，管理员看板中会突出显示该设备，提醒管理层关注；设备状态为"保养中"时，设备在巡检员的任务列表中可能被标记或屏蔽，避免重复巡检。设备表中维护周期字段（maintain_cycle_weeks）与下次保养日期字段（next_maintain_date）的组合，使系统能够自动计算并展示即将到期的保养计划，无需人工推算。

### 5.2.3 巡检管理模块

巡检管理模块面向巡检员角色，是设备现场管理的第一道数据采集环节。模块围绕巡检记录提交与缺陷上报两个核心功能展开，同时提供面向巡检员的个人工作仪表盘。

```mermaid
flowchart TB
    subgraph PatrolModule["巡检管理模块"]
        direction TB

        subgraph Dashboard["巡检仪表盘"]
            D["当日巡检数量"]
            D1["异常发现数量"]
            D2["待审核缺陷数"]
            D3["设备清单"]
            D4["近期缺陷列表"]
        end

        subgraph Inspection["巡检记录提交"]
            I1["选择目标设备"]
            I2["记录巡检结果"]
            I3["填写现场备注"]
            I4["自动时间戳"]
            I5["inspection记录入库"]
        end

        subgraph Defect["缺陷上报"]
            F1["填写缺陷描述"]
            F2["选择严重程度"]
            F3["上传现场照片"]
            F4["关联设备信息"]
            F5["自动状态: 待审核"]
        end
    end

    D --> I1
    I2 -->|"正常"| I5
    I2 -->|"异常"| F1
    F5 --> D2
    I5 --> D
```

巡检仪表盘是巡检员登录后的默认视图，集中展示当日工作进展。模块通过聚合InspectionRepository与DefectRepository的查询结果，计算出当日巡检总数、当日异常发现数与待审核缺陷总数，同时附带设备清单与最近上报的缺陷列表。数据的时间范围限定为当日零时至次日零时，确保仪表盘数据与实际工作进度同步更新。

提交巡检记录时，系统自动为记录附加时间戳而非由用户手工填写，这一设计保证了巡检时间数据的真实性与客观性。巡检结果仅支持"正常"与"异常"两种标准化取值，系统对输入值进行归一化处理，兼容中英文与多种表达形式。当巡检结果为"异常"时，流程自动导向缺陷上报界面，巡检员可在此基础上补充缺陷的详细描述与现场照片，无需重复选择目标设备。

缺陷上报功能支持关联设备巡检记录，使缺陷能够追溯到具体的巡检事件。严重程度字段（低/中/高）用于在管理员审核时区分缺陷优先级，高严重程度的缺陷应优先安排维修资源。系统支持上传现场照片作为缺陷的视觉证据，照片通过FileStorageService处理后存储至服务器文件系统，数据库中仅保存访问路径。缺陷提交后自动进入待审核状态，等待管理员审核决策。

### 5.2.4 维修管理模块

维修管理模块面向维修员角色运作，是缺陷处理与保养计划执行的核心业务模块。维修员从系统中获取待处理的任务列表，提交维修记录并登记物料消耗，系统根据维修结果自动更新缺陷状态与设备维护周期。

```mermaid
flowchart TB
    subgraph RepairModule["维修管理模块"]
        direction TB

        subgraph RepairDashboard["维修仪表盘"]
            RD1["待处理缺陷工单"]
            RD2["待执行保养计划"]
            RD3["近期维修记录"]
            RD4["逾期保养设备"]
            RD5["七日内到期保养"]
        end

        subgraph RecordSubmit["维修记录提交"]
            RS1["选择关联缺陷/计划"]
            RS2["选择维修类型<br/>保养|维修"]
            RS3["填写维修描述"]
            RS4["登记物料消耗"]
            RS5["提交结果<br/>已完成|需跟进"]
        end

        subgraph AutoProcess["自动处理"]
            AP1["扣减物料库存"]
            AP2["更新缺陷状态"]
            AP3["更新设备维护周期"]
        end
    end

    RD1 --> RS1
    RD2 --> RS1
    RS4 --> AP1
    RS5 --> AP2
    RS5 -->|"保养类型"| AP3
```

维修仪表盘为维修员提供全面任务视图。模块从DefectRepository获取所有审核通过且未完成关闭的缺陷工单，作为维修员的待办任务清单；同时从MaintenancePlanRepository获取所有已审核通过的保养计划，展示待执行的定期保养任务。仪表盘还单独列出已逾期（nextMaintainDate早于今日）与即将到期（七日内）的设备保养清单，帮助维修员合理规划工作优先级。近期维修记录列表展示最近完成的维修作业，便于维修员回顾工作历史。

维修记录提交是该模块的核心业务操作。维修员提交记录时必须指定关联对象，即该维修作业是针对哪个缺陷还是哪个保养计划，两者至少填写其一。维修类型区分"保养"与"维修"两种业务场景，类型的不同决定了后续系统行为的差异——保养类型的记录会触发设备维护周期的自动更新，而维修类型的记录则不会。

物料消耗登记是维修记录提交中的关键环节。每一条物料消耗记录包含物料编号与消耗数量，系统在处理消耗请求时，首先检查物料当前库存是否充足，若库存不足则拒绝提交并返回提示。库存充足时，系统自动执行库存扣减操作，同时生成物料消耗明细记录（MaterialUsage）。这种自动扣减机制确保了物料台账与实际消耗的实时一致，避免了手工录入库存数据可能产生的人为错误。

当维修结果填写为"已完成"时，系统自动将关联缺陷的状态更新为"已完成"，并记录缺陷的实际关闭时间。这一机制将维修记录提交与缺陷状态更新绑定在同一个业务操作中，避免了维修员遗漏状态更新步骤。若维修结果为"需跟进"，则缺陷状态保持在"维修中"，提醒后续继续处理。

保养类型的维修记录还会触发设备维护周期的自动更新逻辑。系统读取设备表中预设的维护周期（maintainCycleWeeks），将lastMaintainDate更新为本次保养的实际日期，并根据维护周期自动计算并设置nextMaintainDate为lastMaintainDate加上周期周数。这一机制使得设备的维护周期管理形成自动化闭环，管理员在看板中看到的设备保养到期提醒始终基于最新的实际保养数据计算。

### 5.2.5 看板管理模块

看板管理模块为不同角色提供定制化的数据概览，是系统数据聚合与决策支持的核心模块。模块的设计原则是按角色职责差异提供差异化的数据视角，同时保证数据的一致性与时效性。

```mermaid
flowchart LR
    subgraph Dashboard["看板管理模块"]
        direction TB

        subgraph AdminDash["管理员看板<br/>/api/dashboard/summary"]
            A1["待审批保养计划数"]
            A2["待审核缺陷数"]
            A3["本月审批通过数"]
            A4["本月审批驳回数"]
            A5["逾期保养计划数"]
            A6["未关闭缺陷数"]
            A7["待审批计划详情列表"]
            A8["待审核缺陷详情列表"]
        end

        subgraph PatrolDash["巡检员看板<br/>/api/mini/patrol/dashboard"]
            P1["当日巡检总数"]
            P2["当日异常发现数"]
            P3["待审核缺陷数"]
            P4["设备清单"]
            P5["最近上报缺陷"]
        end

        subgraph RepairDash["维修员看板<br/>/api/mini/repair/dashboard"]
            R1["待处理缺陷工单"]
            R2["待执行保养计划"]
            R3["近期维修记录"]
            R4["逾期保养设备"]
            R5["七日内到期保养"]
        end
    end

    AdminDash -.-> A7 & A8
    PatrolDash -.-> P4 & P5
    RepairDash -.-> R3
```

管理员看板的定位是系统全局运营监控。模块聚合MaintenancePlanRepository与DefectRepository的全量数据，通过统计计算生成关键指标：待审批保养计划数与待审核缺陷数反映当前待处理工作量；本月审批通过数与驳回数反映审核工作节奏与质量；逾期保养计划数与未关闭缺陷数反映系统的健康状态。指标数据之外，看板还附带待审批计划与待审核缺陷的详细清单，管理员可直接在看板中查看具体内容并跳转至审核页面处理。

看板模块在数据查询时采用时间范围限定策略。例如"本月审批通过数"统计的是当月1日零时至当前时刻的审批记录数，确保数据始终反映最近一个月的运营状况。这种设计使得看板数据具有自解释性，管理员无需额外的时间上下文即可理解数据所代表的业务含义。

巡检员看板与维修员看板分别针对各自角色的工作场景进行数据裁剪。巡检员看板聚焦于"今日"维度的巡检工作进展，时间范围限定为当日零时至当前时刻；维修员看板则展示维修员个人维度的待办任务与工作历史，数据范围不限定时间但限定执行人。两类看板的数据均由PatrolService与RepairService分别提供，保证数据的准确性。

### 5.2.6 物料管理模块

物料管理模块负责维护系统中所有物料物资的基础信息与库存数据，同时支持采购计划的发起与管理。模块与维修管理模块深度耦合，维修过程中的物料消耗直接影响库存数据，采购计划的审批通过直接影响库存增加。

```mermaid
flowchart TB
    subgraph MaterialModule["物料管理模块"]
        direction TB

        subgraph BaseData["物料基础数据"]
            M1["物料编号 唯一标识"]
            M2["物料名称与规格"]
            M3["计量单位"]
            M4["当前库存数量"]
            M5["单价"]
            M6["预警阈值"]
        end

        subgraph Consumption["物料消耗"]
            C1["维修员登记消耗"]
            C2["库存充足性校验"]
            C3["自动扣减库存"]
            C4["生成消耗明细记录"]
        end

        subgraph Purchase["采购计划"]
            P1["新建采购计划"]
            P2["关联设备+计划明细"]
            P3["审批通过"]
            P4["自动入库增加库存"]
        end
    end

    C1 --> C2
    C2 -->|"充足"| C3
    C2 -->|"不足"| E["拒绝提交<br/>提示库存不足"]
    C3 --> C4
    P3 --> P4
```

物料基础数据的设计围绕库存管理的基本需求展开。每种物料拥有全系统唯一的编号（code），支持管理员通过关键词（名称、规格、单位、状态）模糊搜索物料列表。库存数量（stock字段）与预警阈值（alert_threshold字段）的组合使系统具备了自动预警能力——当库存数量低于预警阈值时，管理员在看板上会看到对应的库存不足提示，从而及时发起采购计划。

物料消耗明细表（material_usage）是连接维修记录与物料库存的枢纽表。每一条消耗明细记录关联一次维修记录、一种物料及其消耗数量，同时记录消耗时的单价以支持成本核算。消耗类型（usage_type字段）区分为"维修消耗"与"保养消耗"两类，便于后续的统计分析按消耗类型进行分类汇总。

采购计划管理是物料模块的另一个重要子模块。管理员可发起采购计划申请，采购计划关联具体的设备并包含多条采购明细，每条明细指定物料及采购数量。采购计划提交后进入待审批状态，经审批通过后，系统自动执行入库操作——遍历计划明细中的每种物料，将当前库存增加对应的采购数量。这一自动入库机制消除了手工录入库存的环节，避免了采购计划审批后、入库操作前的数据断层。

### 5.2.7 审核管理模块

审核管理模块是系统的流程控制核心，对缺陷、保养计划和采购计划三类业务对象提供统一的审批管理能力。模块的设计遵循审批与业务状态联动原则，审核结果直接决定业务对象的流转方向。

```mermaid
flowchart TB
    subgraph AuditModule["审核管理模块"]
        direction TB

        subgraph DefectAudit["缺陷审核"]
            DA1["查询待审核缺陷"]
            DA2["查看缺陷详情<br/>设备+描述+照片+严重程度"]
            DA3["审核决策: 通过/驳回"]
            DA4["分配维修员"]
            DA5["记录审核人+时间+意见"]
        end

        subgraph PlanAudit["保养计划审核"]
            PA1["查询待审批保养计划"]
            PA2["查看计划内容<br/>设备+日期+类型"]
            PA3["审核决策: 通过/驳回"]
            PA4["记录审核人+时间+意见"]
        end

        subgraph PurchaseAudit["采购计划审核"]
            PU1["查询待审批采购计划"]
            PU2["查看采购明细<br/>物料+数量+价格"]
            PU3["审核决策: 通过/驳回"]
            PU4["通过时自动入库"]
            PU5["记录审核人+时间+意见"]
        end
    end

    DA3 -->|"通过"| DA4
    PU3 -->|"通过"| PU4

    DA4 -.->|"状态: 维修中"| DState["缺陷状态更新"]
    PU4 -.->|"库存自动增加"| MStock["物料库存更新"]
```

缺陷审核是审核模块中业务影响最为直接的功能。管理员在审核缺陷时，系统提供缺陷的完整上下文信息——包括关联的设备名称、缺陷描述、严重程度、现场照片、上报时间与上报人等。审核决策分为"通过"与"驳回"两种：审核通过时，缺陷状态从"待审核"更新为"维修中"，同时将当前审核人设为默认维修员（repair_user字段）；审核驳回时，缺陷状态更新为"已驳回"，流程终止。

审核模块为每一次审核操作生成审核记录（ApprovalRecord），该记录采用多态设计，通过business_type字段区分审核对象类型（DEFECT、MAINTENANCE_PLAN、PURCHASE_PLAN），business_id字段关联具体的业务对象ID。审核记录中存储审核人、审核时间、审核结果与审核意见，为系统操作提供完整的可追溯性。审核记录不可修改或删除，确保审核行为的不可否认性。

保养计划审核与缺陷审核流程类似，但审核通过后不触发自动分配逻辑，维修员在维修看板中看到已审核通过的保养计划后自行领取执行。采购计划审核通过后，系统触发自动入库逻辑——遍历采购计划明细中的每种物料，将当前库存数量加上采购数量，完成采购到入库的自动化衔接。

### 5.2.8 统计模块

统计模块为系统提供全面的数据分析能力，生成设备维护与缺陷管理两个维度的统计报表。模块的核心设计目标在于将分散的业务数据转化为具有决策参考价值的聚合信息。

```mermaid
flowchart LR
    subgraph Stats["统计模块"]
        direction TB

        subgraph MStats["维修统计"]
            MS1["保养计划总数/已审核/已完成"]
            MS2["维修记录总数/已完成"]
            MS3["逾期保养设备数"]
            MS4["七日内到期设备数"]
            MS5["按计划类型分布"]
            MS6["按设备统计维修频次"]
            MS7["近六月维修月度趋势"]
        end

        subgraph DStats["缺陷统计"]
            DS1["缺陷总数/待审核/维修中/已完成"]
            DS2["按严重程度分布"]
            DS3["按状态分布"]
            DS4["高严重程度缺陷数"]
            DS5["平均关闭时长"]
            DS6["按设备统计缺陷频次"]
            DS7["近六月缺陷月度趋势"]
        end
    end
```

维修统计数据从MaintenancePlanRepository、MaintenanceRecordRepository与EquipmentRepository三个数据源聚合生成。计划维度的统计计算计划总数、已审核计划数、已完成计划数以及计划完成率；记录维度的统计计算维修记录总数与已完成数；设备维度的统计识别当前已逾期的设备数量与七日内即将到期的设备数量，为管理决策提供提前量。

缺陷统计数据从DefectRepository聚合生成，涵盖数量统计、分布统计与效率统计三个层面。数量统计展示缺陷总数及各状态分布；分布统计按严重程度与缺陷状态两个维度进行分组计数；效率统计计算平均关闭时长，即从缺陷上报时间（reportTime）到缺陷关闭时间（finishTime）的平均时间差，该指标反映系统整体缺陷处理效率。

月度趋势统计是模块中最具分析价值的功能。系统维护最近六个月的月度数据桶（bucket），将维修记录与缺陷数据按月份分组计数，生成时间序列数据。这种设计使得系统能够展示近半年的业务量变化趋势，辅助管理层判断设备维护工作的周期性规律与异常波动。

按设备统计维修频次与缺陷频次的排名数据，帮助识别设备故障热点。高频出现维修或缺陷的设备可能是老化严重或运行条件恶劣的设备，统计排名数据为设备的预防性维护决策提供了量化依据。

## 5.3 数据库设计

### 5.3.1 ER模型设计

根据系统的功能需求与实体分析，PortMaint系统的核心实体及其关联关系如下所示。

```mermaid
erDiagram
    USER_ACCOUNT ||--o{ INSPECTION : "提交"
    USER_ACCOUNT {
        bigint id PK
        string username UK
        string password
        string real_name
        string phone
        string role
        string status
    }
    USER_ACCOUNT ||--o{ DEFECT : "上报"
    USER_ACCOUNT ||--o{ MAINTENANCE_RECORD : "执行"
    USER_ACCOUNT ||--o{ APPROVAL_RECORD : "审批"

    EQUIPMENT ||--o{ INSPECTION : "被巡检"
    EQUIPMENT ||--o{ DEFECT : "关联"
    EQUIPMENT ||--o{ MAINTENANCE_PLAN : "编制"
    EQUIPMENT ||--o{ MAINTENANCE_RECORD : "实施"
    EQUIPMENT {
        bigint id PK
        string code UK
        string name
        bigint type_id FK
        string model
        string manufacturer
        string location
        string status
        date service_date
        date last_maintain_date
        date next_maintain_date
        int maintain_cycle_weeks
    }

    EQUIPMENT_TYPE ||--o{ EQUIPMENT : "分类"
    EQUIPMENT_TYPE {
        bigint id PK
        string name UK
    }

    DEFECT ||--o{ APPROVAL_RECORD : "审核"
    DEFECT ||--|| MAINTENANCE_RECORD : "关联"
    DEFECT ||--o| USER_ACCOUNT : "维修员"
    DEFECT {
        bigint id PK
        bigint equipment_id FK
        string defect_desc
        string severity
        string image_url
        string status
        bigint patrol_user_id FK
        bigint review_user_id FK
        string review_result
        bigint repair_user_id FK
        timestamp report_time
        timestamp finish_time
    }

    INSPECTION ||--o| USER_ACCOUNT : "巡检员"
    INSPECTION {
        bigint id PK
        bigint equipment_id FK
        bigint inspector_id FK
        string result
        string remark
        timestamp inspection_time
    }

    MAINTENANCE_PLAN ||--o{ APPROVAL_RECORD : "审批"
    MAINTENANCE_PLAN ||--|| EQUIPMENT : "针对设备"
    MAINTENANCE_PLAN ||--o{ MAINTENANCE_RECORD : "生成记录"
    MAINTENANCE_PLAN {
        bigint id PK
        string plan_name
        bigint equipment_id FK
        string plan_type
        date planned_date
        string description
        string status
        bigint creator_id FK
        timestamp create_time
    }

    MAINTENANCE_RECORD ||--o{ MATERIAL_USAGE : "消耗"
    MAINTENANCE_RECORD ||--|| USER_ACCOUNT : "执行人"
    MAINTENANCE_RECORD ||--|| MAINTENANCE_PLAN : "关联计划"
    MAINTENANCE_RECORD {
        bigint id PK
        bigint defect_id FK
        bigint equipment_id FK
        bigint plan_id FK
        bigint repair_user_id FK
        string description
        timestamp start_time
        timestamp end_time
    }

    MATERIAL ||--o{ MATERIAL_USAGE : "被消耗"
    MATERIAL {
        bigint id PK
        string code UK
        string name
        string spec
        string unit
        int quantity
        int alert_threshold
    }

    PURCHASE_PLAN ||--o{ APPROVAL_RECORD : "审批"
    PURCHASE_PLAN ||--o{ PURCHASE_PLAN_ITEM : "包含"
    PURCHASE_PLAN {
        bigint id PK
        string plan_name
        string applicant
        string status
        timestamp apply_time
    }

    PURCHASE_PLAN_ITEM ||--|| MATERIAL : "采购物料"
    PURCHASE_PLAN_ITEM {
        bigint id PK
        bigint plan_id FK
        bigint material_id FK
        int quantity
    }

    MATERIAL_USAGE {
        bigint id PK
        bigint record_id FK
        bigint material_id FK
        int quantity
    }
```

从ER模型可以看出，系统中的实体关系主要呈现为一对多关联。以设备（Equipment）为中心，其与巡检记录、维修记录、保养计划之间均为一对多关系——一台设备可对应多条巡检记录与多条维修记录。缺陷（Defect）实体与维修记录（MaintenanceRecord）之间为一对一关系，表示一个缺陷对应一次维修处理。审核记录（ApprovalRecord）是一个多态关联实体，同时关联缺陷、保养计划和采购计划三类业务对象，通过记录实体的类型字段区分不同的审批对象，这种设计避免了为每类业务对象分别建立审核表所带来的表结构重复。

### 5.3.2 核心数据表说明

系统共设计13张数据表，涵盖用户、角色、设备、业务流程与物料五大类别。

用户账户表（user_account）存储系统所有用户的身份信息，包含用户名（唯一）、密码摘要、真实姓名、联系方式、角色标识与账户状态。其中角色字段标识用户在系统中的身份，取值为管理员（admin）、巡检员（patrol）或维修员（repair），该字段是RBAC权限控制的基础依据。

设备信息表（equipment）是系统数据量最大、查询最频繁的核心业务表之一。设备编号（code）在全系统中保持唯一，作为设备身份标识。设备状态字段记录设备当前所处状态，如在用、停机、保养中、报废等，状态值直接影响设备是否出现在巡检员的任务列表中。next_maintain_date与maintain_cycle_weeks字段共同决定设备的下次保养提醒时间，系统据此自动计算并在看板中向管理员展示即将到期的保养计划。

巡检记录表（inspection）保存每次巡检作业的结构化数据。巡检员在现场完成巡检后提交记录，系统自动记录巡检时间戳而非由用户手工输入，保证时间数据的真实性。巡检结果仅支持正常与异常两种取值，异常结果将自动触发缺陷上报流程。

缺陷记录表（defect）贯穿缺陷从上报到修复的完整生命周期。status字段控制缺陷的流转状态，依次经历待审核（待审核）、维修中（维修中）、已完成（已完成）三个核心阶段，驳回状态（已驳回）作为审核未通过的终态。系统通过审核记录表（approval_record）中存储的审核人、审核时间与审核结果字段，实现缺陷审批流程的完整可追溯。

维修记录表（maintenance_record）关联缺陷表与保养计划表，同一条维修记录既可能来源于巡检员上报的缺陷，也可能来源于管理员编制的保养计划。维修员在提交维修记录时可指定关联的物料消耗明细，系统自动更新物料库存数量，确保账实一致。

物料信息表（material）存储物料的静态属性与当前库存。alert_threshold字段定义库存预警阈值，当quantity低于该值时，系统在管理员看板中展示库存不足提示。物料消耗明细表（material_usage）记录维修过程中每种物料的实际消耗数量，与维修记录表构成多对多关联，支持一次维修消耗多种物料的场景。

## 5.4 接口设计

### 5.4.1 RESTful API设计规范

PortMaint系统面向微信小程序客户端提供RESTful风格的Web API接口。接口设计遵循以下核心原则：使用HTTP动词（GET、POST、PUT、DELETE）表达对资源的操作语义，GET用于查询，POST用于创建，PUT用于更新，DELETE用于删除；URL路径中仅使用名词表达资源，不包含动词，资源名称采用小写字母与连字符的组合（如inspection-records）；响应数据统一封装为JSON格式，包含状态码、业务数据与提示信息三部分；所有非公开接口均要求在HTTP Header中携带有效JWT令牌进行身份验证。

### 5.4.2 接口总体概览

```mermaid
flowchart TB
    subgraph API["PortMaint RESTful API /api"]
        direction TB

        subgraph Auth["认证接口 /api/auth"]
            A1["POST /login<br/>用户登录"]
            A2["POST /logout<br/>用户登出"]
            A3["GET /me<br/>当前用户信息"]
        end

        subgraph Patrol["巡检接口 /api/mini/patrol"]
            P1["GET /dashboard<br/>巡检仪表盘"]
            P2["POST /inspection<br/>提交巡检记录"]
            P3["POST /defect<br/>上报缺陷"]
            P4["GET /inspections<br/>查询巡检记录"]
            P5["GET /defects<br/>查询缺陷列表"]
        end

        subgraph Repair["维修接口 /api/mini/repair"]
            R1["GET /dashboard<br/>维修仪表盘"]
            R2["POST /record<br/>提交维修记录"]
            R3["GET /records<br/>查询维修记录"]
        end

        subgraph Dashboard["看板接口 /api/dashboard"]
            D1["GET /summary<br/>管理员总览看板"]
        end

        subgraph Stats["统计接口 /api/stats"]
            S1["GET /maintenance<br/>维修统计数据"]
            S2["GET /defect<br/>缺陷统计数据"]
        end

        subgraph Admin["管理接口 /api"]
            M1["/equipment/*<br/>设备管理CRUD"]
            M2["/plans/*<br/>保养计划管理"]
            M3["/material/*<br/>物料管理CRUD"]
            M4["/users/*<br/>用户管理"]
        end

        subgraph Audit["审核接口 /api"]
            AT1["/defects/audit<br/>缺陷审核"]
            AT2["/plans/audit<br/>保养计划审核"]
            AT3["/purchase-plans/audit<br/>采购计划审核"]
        end
    end
```

认证接口处于公开状态，无需令牌即可访问，其他所有接口均要求携带有效JWT令牌。接口按照业务模块进行分组组织，巡检员与维修员主要使用以`/api/mini`为前缀的移动端接口，该组接口返回经过精简的数据结构以适配小程序的展示需求；管理员角色使用`/api`下的管理接口与审核接口，接口返回完整的业务数据并支持更多的管理操作。

### 5.4.3 接口响应格式

系统定义统一的JSON响应封装格式，所有接口的响应均遵循以下结构：

```json
{
  "code": 200,
  "msg": "操作成功",
  "data": { ... }
}
```

其中code为HTTP状态码的业务映射，200表示成功，400表示请求参数错误，401表示未认证，403表示无权限，404表示资源不存在，500表示服务器内部错误。data字段承载实际业务数据，GET类接口返回数据对象或数组，POST/PUT类接口返回新增或更新的数据对象。这种统一的响应封装使前端能够以一致的方式处理各类接口响应，简化了小程序端的错误处理与数据解析逻辑。

## 5.5 关键流程设计

### 5.5.1 缺陷处理全流程

缺陷处理是连接巡检与维修两大业务环节的核心流程，涵盖从巡检员现场发现缺陷到维修员完成修复的全生命周期管理。

```mermaid
flowchart TD
    START["开始"] --> IP["巡检员登录系统"]
    IP --> INS["提交巡检记录<br/>result: 正常|异常"]
    INS --> CHECK{"巡检结果?"}
    CHECK -->|"正常"| DONE1["巡检完成<br/>inspection记录入库"]
    CHECK -->|"异常"| DEFECT["上报缺陷<br/>描述+严重程度+照片"]
    DEFECT --> REVIEW_STATUS["缺陷状态: 待审核"]
    REVIEW_STATUS --> ADMIN_REVIEW{"管理员审核"}
    ADMIN_REVIEW -->|"驳回"| REJECT["缺陷状态: 已驳回"]
    ADMIN_REVIEW -->|"通过"| ASSIGN["分配维修员<br/>缺陷状态: 维修中"]
    ASSIGN --> REPAIR["维修员接单"]
    REPAIR --> DO_REPAIR["执行维修<br/>填写维修描述"]
    DO_REPAIR --> CONSUME["关联物料消耗"]
    CONSUME --> STOCK_UPDATE["物料库存自动扣减"]
    STOCK_UPDATE --> COMPLETE["提交维修记录<br/>缺陷状态: 已完成<br/>finishTime记录"]
    COMPLETE --> DONE2["维修完成"]
    DONE1 & DONE2 --> END["流程结束"]

    REJECT -.->|"可重新上报"| DEFECT
```

在缺陷处理流程中，状态变更遵循严格的前后约束关系。缺陷初始状态为待审核，只有管理员审核通过后才能进入维修环节，审核驳回的缺陷保留在系统中但不再推进至下一阶段。维修员在处理维修工单时，系统支持关联物料消耗明细，每消耗一种物料，系统自动执行库存扣减操作，保证物料台账与实际消耗的一致性。整个流程中产生的所有操作记录（巡检记录、缺陷记录、维修记录）均带有时间戳与操作人标识，为后续的统计分析提供可追溯的数据基础。

### 5.5.2 保养计划审批流程

保养计划审批流程面向管理员编制保养计划并由系统自动跟踪执行进度。

```mermaid
flowchart LR
    START2["开始"] --> ADMIN_CREATE["管理员编制保养计划<br/>指定设备+计划日期+保养类型"]
    ADMIN_CREATE --> PLAN_STATUS["计划状态: 待审批"]
    PLAN_STATUS --> ADMIN_APPROVE{"保养计划审核"}
    ADMIN_APPROVE -->|"通过"| PLAN_APPROVED["计划状态: 已通过<br/>自动计算下次保养日期"]
    ADMIN_APPROVE -->|"驳回"| PLAN_REJECTED["计划状态: 已驳回"]
    PLAN_APPROVED --> EXECUTE["维修员执行保养作业"]
    PLAN_REJECTED -.->|"修改后重新提交"| ADMIN_CREATE
    EXECUTE --> RECORD["提交保养记录<br/>关联物料消耗"]
    RECORD --> UPDATE_CYCLE["自动更新设备<br/>lastMaintainDate<br/>nextMaintainDate"]
    UPDATE_CYCLE --> PLAN_COMPLETE["保养计划完成"]
    PLAN_COMPLETE --> END2["流程结束"]
```

保养计划通过审核后，系统根据设备表中预设的保养周期（maintain_cycle_weeks字段）自动计算下一次保养的计划日期（next_maintain_date），并更新设备表中的last_maintain_date为本次保养的实际完成日期。这一机制使得设备维护周期形成闭环自动化管理，管理员无需手工推算即可在看板中看到所有即将到期的设备保养计划。

### 5.5.3 采购计划管理流程

物料库存不足时，管理员可发起采购计划申请，经审批通过后完成物料采购入库。

```mermaid
flowchart LR
    START3["开始"] --> ADMIN_NEW_PLAN["管理员新建采购计划<br/>添加物料清单+数量"]
    ADMIN_NEW_PLAN --> PURCHASE_STATUS["计划状态: 待审批"]
    PURCHASE_STATUS --> AUDIT_REVIEW{"审批审核"}
    AUDIT_REVIEW -->|"通过"| PURCHASE_APPROVED["计划状态: 已通过"]
    AUDIT_REVIEW -->|"驳回"| PURCHASE_REJECTED["计划状态: 已驳回"]
    PURCHASE_APPROVED --> PURCHASE["执行物料采购"]
    PURCHASE_REJECTED -.->|"修改后重提"| ADMIN_NEW_PLAN
    PURCHASE --> INBOUND["物料入库<br/>自动增加库存数量"]
    INBOUND --> PURCHASE_COMPLETE["采购完成"]
    PURCHASE_COMPLETE --> END3["流程结束"]
```

采购计划与物料管理模块深度集成。审批通过后执行采购入库操作时，系统根据采购计划明细逐项增加物料表中的quantity字段，完成库存数量的自动化更新，避免了手工录入库存数据可能产生的错误。
