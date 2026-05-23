# 第6章 系统实现

## 6.1 开发环境与项目结构

### 6.1.1 开发环境

PortMaint系统采用JDK 21作为运行时环境，充分利用Java 21引入的虚拟线程特性提升系统的并发处理能力。项目构建工具选用Maven，通过在pom.xml中声明式定义Spring Boot、Spring Data JPA、Spring Security等核心依赖及其版本关系，确保项目在不同开发环境之间的构建一致性。

开发阶段使用H2内存数据库，系统启动时自动初始化数据库Schema，无需额外的数据库安装与配置。生产环境可通过修改配置文件无缝切换至MySQL等持久化数据库，JPA的抽象层设计保证了数据库切换过程中业务代码的零改动。前端开发使用微信小程序框架，开发者通过微信开发者工具进行小程序的编写、调试与预览。小程序端的代码组织遵循Vue 3的组件化开发规范，通过Vite作为构建工具实现快速的开发热重载与生产打包。

### 6.1.2 项目分层结构

后端项目遵循经典的三层分层架构模式，自下而上分为数据访问层（Repository层）、业务逻辑层（Service层）与接口表现层（Controller层）。在Spring框架的IoC容器管理下，各层之间通过构造函数注入实现依赖，层与层之间的边界清晰、职责单一。

数据访问层由Spring Data JPA的Repository接口构成，每个实体类对应一个继承自JpaRepository的Repository接口。Repository接口中通过方法命名约定（如findByUsername、countByInspectionTimeBetween）自动生成对应的SQL查询语句，对于复杂的查询场景则使用@Query注解手写JPQL语句实现。值得注意的是，Repository层仅负责与数据库之间的数据交互，不包含任何业务逻辑。

业务逻辑层由Service类构成，每个Service类对应一个或多个相关的Repository接口，承载全部核心业务规则与处理逻辑。Service类通过构造函数注入所需的所有Repository依赖，在业务方法中编排多个Repository操作以完成复杂业务场景。Service层是系统逻辑的核心所在，所有的数据校验、状态流转、业务联动均在此层实现。

接口表现层由Controller类构成，每个Controller类对应一组相关的业务功能。Controller负责接收HTTP请求、调用Service层完成业务处理、构建响应数据并返回给客户端。Controller层同样不包含任何业务逻辑，其职责仅限于请求参数的提取、响应数据的封装与异常情况的错误返回。

## 6.2 核心功能模块实现

本章按照模块维度逐一展开系统核心功能的实现细节，涵盖认证登录（6.2.1）、巡检管理（6.2.2）、维修管理（6.2.3）、审核管理（6.2.4）、物料管理（6.2.5）、小程序端设备查询（6.2.6）、管理后台设备管理（6.2.7）、看板管理（6.2.8）、数据统计（6.2.9）与综合管理（6.2.10）共计十个功能模块。

### 6.2.1 认证登录模块

认证登录模块是整个系统安全体系的基础入口，负责用户的身份验证与会话管理。系统采用JWT（JSON Web Token）实现完全的无状态认证，用户登录成功后服务器生成包含身份信息的签名令牌并返回给客户端，客户端在后续所有请求的HTTP Header中携带该令牌完成身份识别。

登录功能的实现流程如下：AuthController接收POST请求格式的登录参数后，调用AuthService的login方法进行业务处理。AuthService首先对用户名与密码字段进行合法性校验，随后通过UserAccountRepository查询数据库中的用户记录。若用户名不存在或用户状态为禁用状态，则抛出异常终止登录流程；若密码校验通过，则调用JwtTokenProvider生成包含用户名与过期时间的JWT令牌，并将令牌与用户基本信息一并返回给客户端。

JWT令牌的生成使用HMAC-SHA256算法进行签名保护，令牌中仅包含用户名与过期时间两个声明，不携带密码等敏感信息。服务器端持有用于签名验证的密钥字符串，所有令牌的生成与验证均通过该密钥完成。令牌默认有效期为24小时，客户端可根据该值在令牌即将过期前提前刷新会话。

在请求拦截层面，JwtAuthenticationFilter作为Spring Security过滤器链中的一环，在所有业务请求到达Controller之前对HTTP Header中的Bearer令牌进行提取与验证。Filter首先从Authorization Header中提取Bearer令牌前缀后的实际令牌字符串，随后调用JwtTokenProvider解析令牌并验证签名与过期时间。验证通过后，从令牌中提取用户名并设置到Spring Security的SecurityContext中，使后续的业务代码能够通过注入Authentication参数获取当前操作用户的身份信息。验证失败或令牌缺失时，请求继续流向Spring Security的认证判断逻辑，最终由安全配置决定放行或返回401未授权响应。

此外，认证模块还提供当前用户信息查询接口。客户端携带有效令牌访问GET /api/auth/me时，系统从SecurityContext中获取当前用户名，查询数据库获取最新的用户信息并返回给客户端。返回数据中包含用户的真实姓名、角色标识与跳转路径字段，客户端根据跳转路径将用户导航至对应的功能页面，实现不同角色的无感知路由。

认证模块的API接口设计如下表所示。

| 接口路径 | 请求方法 | 功能说明 | 认证要求 |
|---------|---------|---------|---------|
| /api/auth/login | POST | 用户登录，返回JWT令牌和用户信息 | 无需认证 |
| /api/auth/logout | POST | 用户登出 | 需要认证 |
| /api/auth/me | GET | 获取当前登录用户信息 | 需要认证 |

### 6.2.2 巡检管理模块

巡检管理模块面向巡检员角色运作，是设备现场管理的第一道数据采集环节。模块以PatrolController作为入口，定义了巡检仪表盘查询、巡检记录提交与缺陷上报三个核心接口。

巡检仪表盘接口的实现逻辑首先确定当日的时间范围，即当日零时至次日零时，随后分别调用InspectionRepository统计当日巡检总数与当日异常发现数，同时调用DefectRepository统计当前待审核状态的缺陷数量。三项统计数据作为仪表盘的核心指标返回给客户端，同时附带设备清单与最近上报的缺陷列表供巡检员快速查看与操作。

巡检记录提交接口的实现逻辑首先进行请求参数的合法性校验，包括设备编号是否为空、巡检结果是否填写等。校验通过后，系统根据设备编号从EquipmentRepository中加载设备实体，同时通过CurrentUserService从SecurityContext中获取当前登录的巡检员用户信息，随后构建Inspection实体对象并保存至数据库。值得特别说明的是，巡检时间由系统自动设置为当前时刻而非由用户手工输入，这一设计从根本上保证了巡检时间数据的真实性与客观性。此外，巡检结果的输入值经过归一化处理后统一为"正常"或"异常"两种标准化取值，能够同时兼容中文与英文输入。

缺陷上报接口则在巡检记录提交的基础上增加了缺陷特有的字段处理。上报缺陷时，系统根据设备编号加载设备实体后构建Defect实体对象。严重程度字段经过归一化处理后统一存储为"低"、"中"、"高"三种标准取值之一，初始状态自动设置为"待审核"，报告时间设置为当前时刻。上报缺陷时支持上传现场照片，照片文件通过文件存储服务处理后保存至服务器文件系统，数据库中仅存储访问路径。缺陷提交后自动进入待审核状态，等待管理员进行审核决策。

巡检管理模块的API接口设计如下表所示。

| 接口路径 | 请求方法 | 功能说明 |
|---------|---------|---------|
| /api/mini/patrol/dashboard | GET | 获取巡检员工作仪表盘数据 |
| /api/mini/patrol/inspections | POST | 提交巡检记录 |
| /api/mini/patrol/defects | POST | 上报设备缺陷 |
| /api/mini/patrol/defects/upload | POST | 上传缺陷现场照片 |

巡检记录提交及缺陷上报的业务流程如下图所示。

```mermaid
flowchart TD
    START["巡检员打开巡检页面"] --> SELECT["选择目标设备"]
    SELECT --> INPUT["填写巡检结果<br/>（正常 / 异常）"]
    INPUT --> CHECK{"巡检结果?"}
    CHECK -->|"正常"| REMARK["填写现场备注<br/>(可选)"]
    CHECK -->|"异常"| DEFECT["填写缺陷描述<br/>选择严重程度<br/>上传现场照片<br/>(可选)"]
    REMARK --> BUILD_INSP["构建Inspection实体<br/>自动设置巡检时间戳<br/>inspector=当前巡检员"]
    DEFECT --> BUILD_DEFECT["构建Defect实体<br/>严重程度归一化为<br/>低/中/高<br/>status=待审核<br/>patrolUser=当前巡检员<br/>reportTime=当前时刻"]
    BUILD_INSP --> SAVE_INSP["InspectionRepository<br/>save保存至数据库"]
    BUILD_DEFECT --> SAVE_DEFECT["DefectRepository<br/>save保存至数据库"]
    SAVE_INSP --> RESP_INSP["返回巡检记录响应"]
    SAVE_DEFECT --> RESP_DEFECT["返回缺陷记录响应"]
    RESP_INSP --> END_INSP["完成"]
    RESP_DEFECT --> END_DEFECT["进入待审核队列"]
```

### 6.2.3 维修管理模块

维修管理模块面向维修员角色运作，是缺陷处理与保养计划执行的核心业务模块。模块以RepairController作为入口，定义了维修仪表盘查询与维修记录提交两个核心接口。

维修仪表盘接口从DefectRepository获取所有审核通过且未完成关闭的缺陷工单列表，同时从MaintenancePlanRepository获取所有已审核通过的保养计划列表。缺陷列表与保养计划列表均按时间倒序排列并限制返回数量为20条，确保仪表盘数据的时效性与展示效率。仪表盘还根据设备的nextMaintainDate字段计算当前已逾期的保养设备与七日内即将到期的保养设备，帮助维修员合理规划工作优先级。

维修记录提交接口是模块中最核心的业务操作，实现逻辑涉及多个关键环节的协同处理。在关联对象的确定方面，维修记录提交时必须指定关联对象，即该维修作业是针对哪个缺陷还是哪个保养计划，两者至少填写其一。系统根据传入的缺陷编号或计划编号分别从对应的Repository中加载关联实体，若编号不存在则抛出异常终止提交流程。

在物料消耗的处理方面，每一条维修记录可关联多条物料消耗明细。系统在处理每条物料消耗请求时，首先从MaterialRepository中加载物料实体，然后检查物料当前库存是否充足。若库存数量小于请求消耗数量，系统拒绝提交并返回库存不足的提示信息；若库存充足，系统自动执行库存扣减操作，将物料实体的stock字段减去消耗数量后保存更新，同时生成MaterialUsage实体记录本次消耗的明细信息。所有物料消耗均在同一业务操作中原子性处理，确保账实一致。

在缺陷状态的联动方面，当维修员提交维修记录并指定关联缺陷时，系统根据维修结果自动更新缺陷状态。若维修结果填写为"已完成"，缺陷状态更新为"已完成"并记录缺陷的实际关闭时间；若维修结果填写为"需跟进"，缺陷状态保持在"维修中"。这种联动机制将维修记录提交与缺陷状态更新绑定在同一个业务操作中，有效避免了维修员遗漏状态更新步骤的情况。

在设备维护周期的自动更新方面，当维修类型为"保养"且维修结果为"已完成"时，系统自动执行设备维护周期的更新逻辑。设备表中维护周期字段（maintainCycleWeeks）与上次保养日期字段（lastMaintainDate）共同决定下一次保养的计划日期（nextMaintainDate）。系统将设备的lastMaintainDate更新为本次保养的实际完成日期，并将nextMaintainDate计算为lastMaintainDate加上维护周期周数。这一机制使得设备的维护周期管理形成了自动化的闭环。

维修管理模块的API接口设计如下表所示。

| 接口路径 | 请求方法 | 功能说明 |
|---------|---------|---------|
| /api/mini/repair/dashboard | GET | 获取维修员工作仪表盘数据 |
| /api/mini/repair/records | POST | 提交维修记录 |

维修记录提交的完整业务流程如下图所示。

```mermaid
flowchart TD
    START["维修员在仪表盘<br/>选择待处理缺陷或保养计划"] --> CHOICE{"选择任务类型"}
    CHOICE -->|"缺陷工单"| LOAD_DEFECT["DefectRepository<br/>findById加载缺陷实体"]
    CHOICE -->|"保养计划"| LOAD_PLAN["MaintenancePlanRepository<br/>findById加载保养计划实体"]
    LOAD_DEFECT & LOAD_PLAN --> VALIDATE["校验关联对象存在性"]
    VALIDATE -->|"编号不存在"| ERROR["抛出异常<br/>终止提交流程"]
    VALIDATE -->|"校验通过"| TYPE["选择维修类型<br/>保养 或 维修"]
    TYPE --> DESC["填写维修描述"]
    DESC --> MATERIAL["添加物料消耗明细<br/>（物料编号 + 消耗数量）"]
    MATERIAL --> LOAD_MAT["MaterialRepository<br/>加载物料实体"]
    LOAD_MAT --> CHECK_STOCK{"库存是否充足?"}
    CHECK_STOCK -->|"不足"| REJECT["抛出异常<br/>拒绝提交<br/>提示库存不足"]
    CHECK_STOCK -->|"充足"| DEDUCT["自动扣减物料库存<br/>material.stock -= 消耗数量"]
    DEDUCT --> SAVE_USAGE["MaterialUsageRepository<br/>saveAll保存消耗明细记录"]
    SAVE_USAGE --> RESULT["选择维修结果<br/>已完成 或 需跟进"]
    RESULT --> UPDATE_DEFECT{"是否关联缺陷?"}
    UPDATE_DEFECT -->|"是"| CHECK_RES{"维修结果?"}
    UPDATE_DEFECT -->|"否"| UPDATE_CYCLE{"维修类型=保养?"}
    CHECK_RES -->|"已完成"| CLOSE["defect.status=已完成<br/>finishTime=当前时刻"]
    CHECK_RES -->|"需跟进"| REPAIRING["defect.status=维修中"]
    CLOSE & REPAIRING --> SET_REP["defect.repairUser<br/>=当前维修员"]
    SET_REP --> UPDATE_CYCLE
    UPDATE_CYCLE -->|"是"| AUTO_CYCLE["自动更新设备维护周期<br/>equipment.lastMaintainDate<br/>=本次保养日期<br/>equipment.nextMaintainDate<br/>=lastMaintainDate<br/>+维护周期周数"]
    UPDATE_CYCLE -->|"否"| REC
    AUTO_CYCLE --> REC["MaintenanceRecordRepository<br/>save保存维修记录"]
    REJECT -.->|"补充库存后重新提交"| MATERIAL
    REC --> RESP["返回维修记录响应"]
    RESP --> END["完成"]
```

### 6.2.4 审核管理模块

审核管理模块是系统的流程控制核心，对缺陷、保养计划和采购计划三类业务对象提供统一的审批管理能力。模块以AuditController作为入口，定义了缺陷审核、保养计划审核与采购计划审核三组接口。

缺陷审核接口的实现逻辑首先根据缺陷编号从DefectRepository中加载缺陷实体，随后获取当前审核人的身份信息。审核请求包含审核结果（通过或驳回）与可选的审核意见两个关键字段。系统根据审核结果更新缺陷实体的状态字段：审核通过时，缺陷状态从"待审核"更新为"维修中"，同时将当前审核人设为默认维修员；审核驳回时，缺陷状态更新为"已驳回"。审核完成后，系统生成一条ApprovalRecord审核记录，存储审核人、审核时间、审核结果与审核意见，为审核行为提供完整的可追溯性。

保养计划审核接口的实现逻辑与缺陷审核流程基本一致，根据计划编号加载MaintenancePlan实体后，根据审核结果更新计划状态字段。审核通过时，计划状态更新为"已审批"；审核驳回时，计划状态更新为"已驳回"。审核过程中同样生成对应的ApprovalRecord记录以保证审核行为的可追溯性。

采购计划审核接口在审核通过后额外触发自动入库逻辑，这一点与缺陷审核和保养计划审核存在显著差异。系统首先检查该采购计划是否此前已通过审核，以防止重复入库操作。随后遍历采购计划明细中的每种物料，将物料实体的当前库存数量加上采购数量，完成从审批到入库的自动化衔接。这种设计消除了手工录入库存的环节，有效避免了采购计划审批后、入库操作前的数据断层。

审核管理模块的API接口设计如下表所示。

| 接口路径 | 请求方法 | 功能说明 |
|---------|---------|---------|
| /api/defects/audits | GET | 查询缺陷审核列表，支持按审核结果过滤 |
| /api/defects/{id}/review | POST | 审核缺陷，做出通过或驳回决策 |
| /api/maintenance-plans/audits | GET | 查询保养计划审核列表，支持按计划状态过滤 |
| /api/maintenance-plans/{id}/review | POST | 审核保养计划，做出通过或驳回决策 |
| /api/purchase-plans/audits | GET | 查询采购计划审核列表，支持按计划状态过滤 |
| /api/purchase-plans/{id}/review | POST | 审核采购计划，通过时触发自动入库 |

缺陷审核的业务流程如下图所示。

```mermaid
flowchart LR
    START["管理员进入<br/>缺陷审核页面"] --> LOAD["DefectRepository.findAll<br/>加载所有缺陷记录"]
    LOAD --> FILTER["按审核结果过滤<br/>查看待审核缺陷列表"]
    FILTER --> SELECT["选择待审核缺陷<br/>查看缺陷详情"]
    SELECT --> CHECK["查看缺陷信息详情"]
    CHECK --> DETAIL["设备名称、缺陷描述<br/>严重程度、现场照片<br/>上报时间、上报人"]
    DETAIL --> DECISION{"做出审核决策"}
    DECISION -->|"通过"| PASS["defect.reviewResult=通过<br/>defect.status=维修中<br/>defect.reviewUser=当前审核人<br/>defect.reviewTime=当前时刻"]
    DECISION -->|"驳回"| REJECT_P["defect.reviewResult=驳回<br/>defect.status=已驳回<br/>defect.reviewUser=当前审核人<br/>defect.reviewTime=当前时刻"]
    PASS & REJECT_P --> RECORD["ApprovalRecordRepository<br/>保存审核记录<br/>记录审核人、时间<br/>审核结果与意见"]
    RECORD --> RESP["返回审核后缺陷信息"]
    RESP --> END["完成"]
```

### 6.2.5 物料管理模块

物料管理模块负责维护系统中所有物料物资的基础信息与库存数据，同时支持采购计划的发起与管理。模块以MaterialController作为入口，定义了物料列表查询、物料消耗明细查询、采购计划列表查询与新建采购计划四个核心接口。

物料列表查询接口通过MaterialRepository获取所有物料实体，按主键倒序排列后返回。系统支持按关键词对物料名称、规格、单位、状态进行模糊匹配过滤，这一设计显著提升了大批量物料数据环境下的检索效率。

物料消耗明细查询接口通过MaterialUsageRepository获取所有物料消耗记录，按创建时间倒序排列。与物料列表查询类似，该接口同样支持按关键词过滤，过滤条件涵盖设备名称、物料名称、物料规格与消耗类型等多个维度。

采购计划列表查询接口从PurchasePlanRepository获取所有采购计划实体，按创建时间倒序排列。系统将采购计划明细从关联的PurchasePlanItemRepository中加载并组装到响应数据中，同时生成物料名称摘要。摘要的生成规则为：若计划包含不超过三条物料明细，则将物料名称以顿号连接；若超过三条，则显示前三条物料名称后附加"等"字。这一设计使得在列表展示时用户能够快速了解计划的主要内容。

新建采购计划接口的实现流程首先对设备编号、计划标题与计划明细的完整性进行校验，校验通过后根据设备编号加载设备实体并获取当前操作用户的身份信息。值得特别说明的是，采购计划编号由系统自动生成，格式为"CG"+当前时间戳字符串（精确到秒），这一规则确保了编号在全系统中的唯一性。计划明细中的每条记录依次校验数量是否大于零、物料编号是否存在，然后根据物料编号加载物料实体并读取其当前单价用于成本计算。所有计划明细构建完成后，通过批量保存操作一次性写入数据库，采购计划初始状态为"待审批"。

物料管理模块的API接口设计如下表所示。

| 接口路径 | 请求方法 | 功能说明 |
|---------|---------|---------|
| /api/materials | GET | 查询物料列表，支持按关键词模糊搜索 |
| /api/material-usage | GET | 查询物料消耗明细，支持按关键词过滤 |
| /api/purchase-plans | GET | 查询采购计划列表，支持按关键词搜索 |
| /api/purchase-plans | POST | 新建采购计划，填写设备关联与物料明细 |

### 6.2.6 小程序端设备查询模块

设备查询模块为巡检员和维修员提供设备信息检索能力，是其执行巡检与维修任务时的基础数据支撑。模块以EquipmentController作为入口，定义了设备列表查询与设备详情查询两个接口，路径前缀为`/api/mini/equipment`。

设备列表查询接口通过EquipmentRepository获取所有设备实体，按主键倒序排列后返回给客户端。返回数据中包含设备编号、名称、型号、类型、生产厂家、安装位置、运行状态、维护周期等基本信息，供巡检员在提交巡检记录或维修员在提交维修记录时选择目标设备。

设备详情查询接口根据设备ID从数据库中加载设备完整信息。模块通过EquipmentRepository的findWithTypeById方法，利用JPA的关联查询机制一次性加载设备类型信息，避免N+1查询问题。若设备ID不存在，接口返回404错误响应与"设备不存在"的提示消息。返回数据中额外包含设备的启用日期、上次保养日期、下次保养日期与维护周期周数，为巡检员判断设备是否逾期保养提供数据依据。

小程序端设备查询的API接口设计如下表所示。

| 接口路径 | 请求方法 | 功能说明 |
|---------|---------|---------|
| /api/mini/equipment | GET | 获取设备全量列表，供巡检/维修时选择设备 |
| /api/mini/equipment/{id} | GET | 按设备ID获取设备详情，含设备类型与维护周期信息 |

### 6.2.7 管理后台设备管理模块

管理后台设备管理模块面向管理员角色，提供更丰富的设备信息查询能力。与小程序端的设备查询模块相比，管理后台端在基础查询之上额外提供了设备全生命周期时间线功能，帮助管理员从时间维度全面掌握单台设备的历史运行情况。模块以AdminEquipmentController作为入口，路径前缀为`/api/equipment`。

设备列表查询与详情查询接口的实现逻辑与小程序端设备查询模块基本一致，均通过EquipmentService进行设备数据的检索与组装。然而管理后台的设备详情视图为管理员提供了完整的管理视角——返回数据中包含了设备的全部静态属性与动态状态信息，管理员的审核与决策均依赖这些数据的准确性。

设备全生命周期时间线是管理后台设备管理模块的核心特色功能。该接口接收设备ID后，首先校验设备是否存在，随后分别从MaintenancePlanRepository、MaintenanceRecordRepository、DefectRepository与InspectionRepository中查询与该设备关联的最近20条保养计划、维修记录、缺陷记录与巡检记录。四类数据按时间倒序排列后封装为EquipmentTimelineResponse统一返回。管理员通过该时间线能够在单页视图中完整了解一台设备的全生命周期运行轨迹——从巡检发现异常、缺陷上报与审核、维修处理到定期保养执行的完整历程。

管理后台设备管理的API接口设计如下表所示。

| 接口路径 | 请求方法 | 功能说明 |
|---------|---------|---------|
| /api/equipment | GET | 获取设备全量列表，供管理员全局查看 |
| /api/equipment/{id} | GET | 按设备ID获取设备完整详情信息 |
| /api/equipment/{id}/timeline | GET | 获取该设备的全生命周期时间线（保养计划、维修记录、缺陷记录、巡检记录） |

设备全生命周期时间线的数据查询流程如下图所示。

```mermaid
flowchart TD
    START["管理员点击设备详情"] --> CHECK["校验设备ID是否存在<br/>AdminEquipmentService<br/>调用EquipmentService.getEquipment"]
    CHECK -->|"设备不存在"| ERROR["返回404<br/>设备不存在"]
    CHECK -->|"设备存在"| QUERY_PLAN["MaintenancePlanRepository<br/>findTop20ByEquipmentId<br/>按startTime倒序"]
    QUERY_PLAN --> QUERY_RECORD["MaintenanceRecordRepository<br/>findTop20ByEquipmentId<br/>按maintenanceTime倒序"]
    QUERY_RECORD --> QUERY_DEFECT["DefectRepository<br/>findTop20ByEquipmentId<br/>按reportTime倒序"]
    QUERY_DEFECT --> QUERY_INSPECTION["InspectionRepository<br/>findTop20ByEquipmentId<br/>按inspectionTime倒序"]
    QUERY_INSPECTION --> ASSEMBLE["组装EquipmentTimelineResponse<br/>分别转换为ItemResponse列表"]
    ASSEMBLE --> RESP["返回完整时间线数据"]
    RESP --> END["完成"]
```

### 6.2.8 看板管理模块

看板管理模块为管理员提供系统全局运营监控视图，是管理员登录后的默认展示页面。模块以DashboardController作为入口，定义了一个聚合式的全局运营看板接口，路径为`/api/dashboard/summary`。

看板接口的实现逻辑从MaintenancePlanRepository与DefectRepository中加载全量保养计划与缺陷数据，通过一系列聚合计算生成关键运营指标。指标分为两大类：一类是统计计数指标，包括待审批保养计划数、待审核缺陷数、本月审批通过总数、本月审批驳回总数、逾期保养计划数、未关闭缺陷数六项；另一类是待处理事项的详细清单，包括前八条待审批保养计划详情与前八条待审核缺陷详情，供管理员直接在查看板上处理最紧急的事项。

待审批保养计划数的统计规则为：遍历所有保养计划，筛选计划状态为"待审核"的记录并计数。待审核缺陷数同理，筛选缺陷状态为"待审核"的记录并计数。本月审批通过总数的计算规则为：分别对保养计划与缺陷数据中审核结果为"通过"且审核时间在本月范围内的记录进行统计后求和，审核结果输入值经过归一化处理后统一判断。逾期保养计划数则筛选计划结束时间早于当日且计划状态不为"已完成"的记录。

待处理事项的详细列表按时间倒序排列后各截取前八条，确保看板展示的数据量适中且聚焦于最紧急的事项。管理员在看板中直接点击某一待审批计划或待审核缺陷后，系统导航至对应的审核操作页面完成审批。

看板管理模块的API接口设计如下表所示。

| 接口路径 | 请求方法 | 功能说明 |
|---------|---------|---------|
| /api/dashboard/summary | GET | 获取管理员全局运营看板数据（关键指标 + 待办清单） |

看板数据的聚合计算流程如下图所示。

```mermaid
flowchart TD
    START["管理员访问看板"] --> LOAD["MaintenancePlanRepository.findAll<br/>DefectRepository.findAll<br/>加载全量数据"]
    LOAD --> CALC_TODAY["计算当日日期<br/>计算本月起始时间"]
    CALC_TODAY --> PENDING_PLAN["筛选planStatus=待审核<br/>→ pendingPlanCount"]
    PENDING_PLAN --> PENDING_DEFECT["筛选defectStatus=待审核<br/>→ pendingDefectCount"]
    PENDING_DEFECT --> APPROVED["筛选reviewResult=通过<br/>且reviewTime≥本月1日<br/>→ approvedThisMonthCount"]
    APPROVED --> REJECTED["筛选reviewResult=驳回<br/>且reviewTime≥本月1日<br/>→ rejectedThisMonthCount"]
    REJECTED --> OVERDUE["筛选endTime<当日<br/>且planStatus≠已完成<br/>→ overduePlanCount"]
    OVERDUE --> OPEN_DEFECT["筛选status≠已完成<br/>且status≠驳回<br/>→ openDefectCount"]
    OPEN_DEFECT --> LIST_PLAN["待审批计划按时间倒序<br/>截取前8条→ pendingPlans"]
    LIST_PLAN --> LIST_DEFECT["待审核缺陷按时间倒序<br/>截取前8条→ pendingDefects"]
    LIST_DEFECT --> RESP["封装DashboardSummary<br/>返回12项数据"]
    RESP --> END["完成"]
```

### 6.2.9 数据统计模块

数据统计模块为管理员提供多维度的数据分析报表，帮助管理员从数据层面了解系统的整体运营状况、发现潜在问题并支撑管理决策。模块以StatsController作为入口，定义了维修统计、缺陷统计与物料消耗统计三个分析接口，路径前缀为`/api/stats`。

维修统计接口从MaintenancePlanRepository、MaintenanceRecordRepository与EquipmentRepository中加载全量数据，通过聚合计算生成十项维修维度的关键统计指标。统计结果中，保养计划总数、已审批数与已完成数反映保养计划的整体执行进度；维修记录总数与已完成数反映维修作业的产出效率；逾期保养设备数与七日内到期保养设备数则为管理层的资源调度提供预警数据。此外，接口还计算并返回保养计划完成率与维修记录完成率两项百分率指标，便于直观评估工作质量。基础计数指标之外，接口还计算了保养计划的状态分布、计划类型分布、按设备维度的维修频次排名与前六个月的维修月度趋势，形成多维度的维修数据分析视图。

缺陷统计接口从DefectRepository中加载全量缺陷数据，通过聚合计算生成九项缺陷维度的关键统计指标。统计结果中，缺陷总数、待审核数、维修中数、已完成数反映缺陷处理的全流程进度分布；审核通过数与驳回数反映审核工作的质量与效率；高严重程度缺陷数则为管理层识别重点关注设备提供依据。接口还额外计算了两项重要指标：缺陷完成率以百分率形式展示整体处置效能；平均关闭时长精确到0.1小时，反映从缺陷上报到最终关闭的平均响应时效。缺陷严重程度分布、状态分布、按设备维度的缺陷频次排名与前六个月缺陷月度趋势共同构成了缺陷维度的完整分析视图。

物料消耗统计接口由MaterialStatsService独立提供，通过对MaterialUsageRepository中消耗明细数据的多维度聚合，生成按消耗类型分布、按物料排名、按设备排名与近六个月月度成本趋势四类统计数据。月度成本趋势的计算以消耗总额（消耗数量乘以单价）为聚合值，而非消耗次数，更准确地反映了物料成本的时间变化规律。

数据统计模块的API接口设计如下表所示。

| 接口路径 | 请求方法 | 功能说明 |
|---------|---------|---------|
| /api/stats/maintenance | GET | 获取维修维度统计（保养计划进度、维修产出、设备预警、月度趋势） |
| /api/stats/defect | GET | 获取缺陷维度统计（流程进度、审核质量、平均关闭时长、月度趋势） |
| /api/stats/material | GET | 获取物料消耗统计（消耗类型分布、物料/设备排名、月度成本趋势） |

缺陷统计数据的聚合计算流程如下图所示。

```mermaid
flowchart TD
    START["管理员进入<br/>数据统计页面"] --> LOAD["DefectRepository.findAll<br/>加载全量缺陷数据"]
    LOAD --> COUNTS["基础计数统计<br/>totalDefectCount<br/>pendingReviewCount (status=待审核)<br/>repairingCount (status=维修中)<br/>completedCount (status=已完成)"]
    COUNTS --> AUDIT["审核统计<br/>approvedCount (reviewResult=通过)<br/>rejectedCount (reviewResult=驳回)"]
    AUDIT --> SEVERITY["风险统计<br/>highSeverityCount (severity=高)"]
    SEVERITY --> RATE["效能计算<br/>completedRate<br/>= completedCount / totalDefectCount<br/>averageCloseHours<br/>= avg(finishTime - reportTime)"]
    RATE --> DISTRIB["分布统计<br/>按severity分组 → 严重程度分布<br/>按status分组 → 状态分布<br/>按equipment分组 → 设备排名"]
    DISTRIB --> MONTHLY["月度趋势<br/>按reportTime分组<br/>填充近6个月空桶<br/>→ 缺陷月度趋势"]
    MONTHLY --> RESP["封装DefectStatsResponse<br/>返回13项统计数据"]
    RESP --> END["完成"]
```

### 6.2.10 综合管理模块

综合管理模块为管理员提供对系统核心业务实体的集中管理能力，涵盖保养计划、维修记录、巡检记录、缺陷记录、用户信息与角色信息六类实体的查询与部分更新操作。模块以ManagementController作为入口，各接口均位于`/api`路径下，与审核管理模块、物料管理模块共享同一路由前缀。

保养计划列表查询、维修记录列表查询、巡检记录列表查询与缺陷记录列表查询四个接口的实现逻辑基本一致，均从对应的Repository中加载全量实体数据，按各自的时间字段倒序排列后转换为标准化的响应格式返回。这种一致的设计简化了前端页面的数据渲染逻辑——管理员在不同实体列表页面中的数据获取方式与响应格式遵循相同的约定。

用户管理是综合管理模块中唯一支持更新操作的子模块。用户列表查询接口从UserAccountRepository中加载所有用户实体，返回数据中包含用户基本信息、关联角色信息、账户状态与创建时间，管理员可在用户列表页面中浏览与筛选。用户信息更新接口接收用户ID与更新请求后，首先校验用户是否存在，随后根据请求中的角色ID与状态信息分别更新用户的角色关联与账户状态。角色更新时，系统从RoleRepository中加载目标角色实体并设置到用户实体的role字段上；状态更新则在用户状态字段有值且非空时执行。更新完成后将最新的用户信息返回，前端页面实时反映变更结果。

角色列表查询接口从RoleRepository中加载所有角色实体并按主键升序排列，返回角色ID、角色名称与角色描述三项基本字段。角色列表数据在管理员配置用户角色时以前端下拉选择框的形式使用。

综合管理模块的API接口设计如下表所示。

| 接口路径 | 请求方法 | 功能说明 |
|---------|---------|---------|
| /api/maintenance-plans | GET | 获取保养计划全量列表，按计划开始时间倒序 |
| /api/maintenance-records | GET | 获取维修记录全量列表，按维修时间倒序 |
| /api/inspections | GET | 获取巡检记录全量列表，按巡检时间倒序 |
| /api/defects | GET | 获取缺陷记录全量列表，按上报时间倒序 |
| /api/users | GET | 获取用户列表，含角色信息与账户状态 |
| /api/users/{id} | PUT | 更新指定用户的角色与账户状态 |
| /api/roles | GET | 获取角色列表，用于用户管理中的角色分配 |

## 6.3 数据库实现

### 6.3.1 实体类映射策略

系统的实体类采用JPA注解进行数据库表结构的映射定义。每个实体类使用@Entity注解标识为JPA实体，通过@Table注解指定对应的数据库表名。实体类继承自BaseEntity基类，该基类中定义了统一的Long类型主键字段与版本控制字段，为所有实体提供了统一的主键管理策略。

关联关系的映射使用@ManyToOne注解定义多对一关系，通过@JoinColumn指定外键列名与关联规则。系统为所有多对一关联统一设置延迟加载策略（FetchType.LAZY），避免在查询主实体列表时一次性加载过多关联数据造成的性能问题。

实体中的基本字段使用@Column注解进行映射配置，指定列名、是否可为空、字段长度与精度等属性。对于长文本字段（如缺陷描述、维修描述），则使用columnDefinition属性指定具体的数据库列类型（如TEXT），确保大文本内容能够正确存储与检索。

系统的核心实体类及其对应的数据表映射关系如下表所示。

| 实体类名 | 数据库表名 | 主要关联关系 |
|---------|-----------|------------|
| UserAccount | user | 多对一关联Role |
| Equipment | equipment | 多对一关联EquipmentType |
| Inspection | inspection | 多对一关联Equipment、UserAccount（inspector） |
| Defect | defect | 多对一关联Equipment、Inspection、<br/>UserAccount（patrolUser/reviewUser/repairUser） |
| MaintenancePlan | maintenance_plan | 多对一关联Equipment、UserAccount（creator/reviewUser） |
| MaintenanceRecord | maintenance_record | 多对一关联MaintenancePlan、Defect、<br/>Equipment、UserAccount |
| Material | material | 无关联 |
| MaterialUsage | material_usage | 多对一关联MaintenanceRecord、Equipment、Material |
| PurchasePlan | purchase_plan | 多对一关联Equipment、UserAccount（creator/reviewUser） |
| PurchasePlanItem | purchase_plan_item | 多对一关联PurchasePlan、Material |
| ApprovalRecord | approval_record | 多对一关联UserAccount（approver） |

### 6.3.2 查询优化策略

系统采用EntityGraph注解解决N+1查询问题。在定义Repository接口时，对需要同时加载关联实体的查询方法添加EntityGraph配置，指定需要预先加载的关联路径。以DefectRepository为例，其findAll方法配置了equipment、inspection、patrolUser、reviewUser、repairUser等多个关联路径，使得在查询缺陷列表时能够一次性将所有关联信息加载到内存中，避免了为每个缺陷单独发起关联查询而导致的N+1问题。

系统各Repository中的查询优化配置如下表所示。

| Repository接口 | 查询方法 | EntityGraph配置 |
|---------------|---------|---------------|
| UserAccountRepository | findAll、findByUsername | attributePaths = "role" |
| EquipmentRepository | findAll、findWithTypeById | attributePaths = "type" |
| InspectionRepository | findAll、findTop10ByOrderByInspectionTimeDesc | attributePaths = {"equipment", "inspector"} |
| DefectRepository | findAll、findById、findTop10ByOrderByReportTimeDesc、<br/>findOpenDefects、findApprovedOpenDefects | attributePaths = {"equipment", "inspection", "patrolUser", "reviewUser", "repairUser"} |
| MaintenancePlanRepository | findAll、findById及所有按状态查询方法 | attributePaths = {"equipment", "creator", "reviewUser"} |

对于需要按条件过滤的复杂查询场景，系统使用@Query注解手写JPQL语句实现。例如查询审核通过且未关闭的缺陷工单时，使用JPQL语句进行精确过滤，同时配合EntityGraph预加载关联数据，确保在完成过滤的同时兼顾查询性能。

### 6.3.3 数据一致性保障

系统在业务操作中通过事务管理保障数据一致性。维修记录提交业务中，物料库存的扣减与MaterialUsage记录的生成在同一事务中完成，确保库存扣减与消耗明细记录要么同时成功要么同时失败。采购计划审批通过后的自动入库操作同样在事务保护下执行，保证物料库存的增加与审核记录的创建保持原子性。

## 6.4 关键技术实现

### 6.4.1 无状态认证机制

系统采用JWT令牌实现无状态认证，令牌贯穿整个会话的生命周期。用户登录成功后，JwtTokenProvider使用HMAC-SHA256算法生成包含用户名与过期时间声明的签名令牌并返回给客户端。客户端将令牌存储在本地，每次发起请求时在HTTP Header中携带。服务器端的JwtAuthenticationFilter在请求到达Controller之前拦截并验证令牌有效性，令牌验证通过后将用户名设置到SecurityContext中供后续业务代码使用。

这种设计使得服务器端无需存储任何会话信息，每一个请求都是自包含且可独立验证的。对于微信小程序这类多端应用场景而言，同一用户可以在不同设备上使用同一令牌访问系统，服务器端无需处理分布式会话同步的复杂性。

JWT认证机制的请求处理流程如下图所示。

```mermaid
flowchart TD
    START["客户端发起HTTP请求<br/>携带Authorization Header"] --> FILTER["JwtAuthenticationFilter<br/>拦截请求"]
    FILTER --> CHECK{"从Header中提取<br/>Bearer令牌"}
    CHECK -->|"无令牌或格式错误"| SECURITY["Spring Security<br/>判断是否需要认证"]
    CHECK -->|"获取到令牌"| VALIDATE["JwtTokenProvider<br/>调用validateToken<br/>验证签名与过期时间"]
    SECURITY -->|"需要认证"| DENY["返回401<br/>未授权响应"]
    SECURITY -->|"无需认证"| PASS["请求放行至Controller"]
    VALIDATE -->|"令牌有效"| CLAIM["从令牌中解析username<br/>设置SecurityContext"]
    VALIDATE -->|"令牌无效/已过期"| DENY
    CLAIM --> PASS
    PASS --> END["Controller处理业务逻辑"]
    DENY -.->|"前端引导用户重新登录"| START
```

### 6.4.2 请求参数归一化处理

系统对用户输入的字符串参数进行统一的归一化处理，能够兼容中文、英文与多种表达形式。这种设计使得前端在提交数据时无需严格匹配后端期望的格式，降低了前后端联调的复杂度，同时在后端保持了数据存储格式的一致性。例如，巡检结果输入"normal"、"Normal"、"正常"均归一化为"正常"，严重程度输入"high"、"高"均归一化为"高"，审核结果输入"APPROVED"、"通过"、"已审批"、"已通过"均归一化为"通过"。系统中的归一化处理场景如下表所示。

| 字段/场景 | 可接受输入 | 归一化输出 |
|----------|----------|----------|
| 巡检结果 | normal、Normal、正常、NORMAL | 正常 |
| 巡检结果 | abnormal、Abnormal、异常、ABNORMAL | 异常 |
| 严重程度 | low、Low、低 | 低 |
| 严重程度 | medium、Medium、中 | 中 |
| 严重程度 | high、High、高 | 高 |
| 缺陷状态 | pending_review、待审核 | 待审核 |
| 缺陷状态 | repairing、维修中 | 维修中 |
| 缺陷状态 | 已完成、完成、closed | 已完成 |
| 审核结果 | approved、通过、已审批、已通过 | 通过 |
| 审核结果 | rejected、驳回、已驳回 | 驳回 |
| 维修类型 | routine、保养 | 保养 |
| 维修类型 | repair、维修 | 维修 |
| 维修结果 | completed、已完成 | 已完成 |
| 维修结果 | follow_up_required、需跟进 | 需跟进 |

### 6.4.3 自动计算与联动更新

系统实现了多处业务层面的自动计算与联动更新逻辑，这些自动化机制消除了手工操作环节，降低了人为错误的风险，同时显著提升了系统的业务处理效率。维修员提交保养类型的维修记录后，系统根据设备的维护周期字段自动计算并更新下次保养日期，无需人工干预。采购计划审批通过后，系统根据计划明细自动执行物料入库操作，自动增加物料库存数量。

系统中的自动计算与联动更新场景如下表所示。

| 触发时机 | 自动处理内容 | 关联字段变更 |
|---------|-----------|------------|
| 巡检记录提交 | 自动设置巡检时间戳 | inspectionTime = 当前时刻 |
| 缺陷上报提交 | 自动设置上报时间戳与初始状态 | reportTime = 当前时刻<br/>status = 待审核 |
| 维修记录提交<br/>关联缺陷且结果=已完成 | 自动更新缺陷状态与关闭时间 | status = 已完成<br/>finishTime = 当前时刻 |
| 维修记录提交<br/>类型=保养且结果=已完成 | 自动更新设备维护周期 | lastMaintainDate = 保养日期<br/>nextMaintainDate = 保养日期 + 维护周期 |
| 采购计划提交 | 自动生成唯一计划编号 | planNo = "CG" + 时间戳 |
| 采购计划审批通过 | 自动执行物料入库操作 | material.stock += 对应采购数量 |

## 6.5 本章小结

本章详细阐述了PortMaint港口设备维护管理系统的具体实现过程。在开发环境与项目结构部分，介绍了JDK 21与Maven的选型理由、三层分层架构的组织方式以及各层之间的协作关系。在核心功能模块实现部分，以实际代码的组织方式为例，描述了认证登录、巡检管理、维修管理、审核管理、物料管理、设备查询与管理、看板管理、数据统计及综合管理十大核心模块的业务实现逻辑与关键处理环节，并通过流程图展示了巡检记录提交、维修记录提交、缺陷审核、设备全生命周期时间线查询、看板数据聚合计算、缺陷统计聚合计算与JWT认证处理的完整处理流程，同时以表格形式汇总了各模块的API接口设计与EntityGraph优化配置。在数据库实现部分，阐述了实体类映射策略、查询优化机制与数据一致性保障措施。在关键技术实现部分，解析了JWT无状态认证机制、请求参数归一化处理与业务自动计算联动等核心技术的实现细节。

通过上述实现，PortMaint系统已具备完整的功能能力，能够满足港口设备日常巡检、缺陷上报、维修处理、保养计划管理、审核审批、物料管理、设备全生命周期追溯、全局运营监控与数据统计分析的全面业务需求，为港口设备的稳定运行提供了有力的信息化支撑。
