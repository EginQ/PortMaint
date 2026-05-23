# 5.X 系统路由设计

## 5.X.1 前端页面路由

PortMaint系统前端采用微信小程序架构，通过小程序的路由配置管理页面导航。系统路由根据用户角色实施差异化访问控制，不同角色登录后进入对应的功能页面。所有路由均通过JWT令牌进行身份验证，中间层拦截器在页面加载前校验用户登录状态与角色权限。系统前端页面路由如5-X表所示。

**表5-X 前端页面路由表**

| 路由路径 | 页面名称 | 权限说明 |
|---------|---------|---------|
| /pages/login/login | 登录页 | 所有用户可访问，已登录自动跳转至角色主页 |
| /pages/admin/dashboard | 管理员看板 | 仅管理员角色可访问 |
| /pages/admin/equipment-list | 设备管理列表 | 仅管理员角色可访问 |
| /pages/admin/equipment-detail | 设备详情 | 仅管理员角色可访问 |
| /pages/admin/maintenance-plans | 保养计划管理 | 仅管理员角色可访问 |
| /pages/admin/maintenance-records | 维修记录管理 | 仅管理员角色可访问 |
| /pages/admin/inspections | 巡检记录管理 | 仅管理员角色可访问 |
| /pages/admin/defects | 缺陷记录管理 | 仅管理员角色可访问 |
| /pages/admin/users | 用户管理 | 仅管理员角色可访问 |
| /pages/admin/materials | 物料管理 | 仅管理员角色可访问 |
| /pages/admin/material-usage | 物料消耗明细 | 仅管理员角色可访问 |
| /pages/admin/purchase-plans | 采购计划管理 | 仅管理员角色可访问 |
| /pages/admin/audit-defects | 缺陷审核列表 | 仅管理员角色可访问 |
| /pages/admin/audit-plans | 保养计划审核列表 | 仅管理员角色可访问 |
| /pages/admin/audit-purchase | 采购计划审核列表 | 仅管理员角色可访问 |
| /pages/admin/stats | 数据统计分析 | 仅管理员角色可访问 |
| /pages/patrol/dashboard | 巡检员工作台 | 仅巡检员角色可访问 |
| /pages/patrol/equipment-select | 选择巡检设备 | 仅巡检员角色可访问 |
| /pages/patrol/inspection-form | 提交巡检记录 | 仅巡检员角色可访问 |
| /pages/patrol/defect-form | 上报设备缺陷 | 仅巡检员角色可访问 |
| /pages/repair/dashboard | 维修员工作台 | 仅维修员角色可访问 |
| /pages/repair/record-form | 提交维修记录 | 仅维修员角色可访问 |
| /pages/repair/material-consume | 登记物料消耗 | 仅维修员角色可访问 |

## 5.X.2 后端API路由

系统后端基于Spring Boot框架构建RESTful API，采用@RequestMapping注解统一配置路由前缀。系统将接口划分为两大类别：面向微信小程序终端的接口（路径前缀`/api/mini/`）与面向管理后台的接口（路径前缀`/api/`）。所有业务接口（除登录与静态资源外）均需在HTTP请求头中携带有效的JWT令牌，由JwtAuthenticationFilter统一拦截校验。系统后端API路由如5-X表所示。

**表5-X 后端API路由表**

| 接口路径 | 请求方法 | 功能说明 | 认证要求 |
|---------|---------|---------|---------|
| **认证模块 /api/auth** | | | |
| /api/auth/login | POST | 用户登录，验证用户名密码后返回JWT令牌 | 无需认证 |
| /api/auth/logout | POST | 用户登出，使当前令牌失效 | 需要认证 |
| /api/auth/me | GET | 获取当前登录用户的角色与权限信息 | 需要认证 |
| **小程序端-设备查询 /api/mini/equipment** | | | |
| /api/mini/equipment | GET | 获取设备列表，用于巡检/维修时选择设备 | 需要认证 |
| /api/mini/equipment/{id} | GET | 根据设备ID获取设备详细信息 | 需要认证 |
| **小程序端-巡检管理 /api/mini/patrol** | | | |
| /api/mini/patrol/dashboard | GET | 获取巡检员工作仪表盘（当日巡检数、异常数、待审核缺陷数） | 需要认证 |
| /api/mini/patrol/inspections | POST | 提交巡检记录，巡检时间由系统自动设置 | 需要认证 |
| /api/mini/patrol/defects | POST | 上报设备缺陷，初始状态为"待审核" | 需要认证 |
| /api/mini/patrol/defects/upload | POST | 上传缺陷现场照片，返回文件访问路径 | 需要认证 |
| **小程序端-维修管理 /api/mini/repair** | | | |
| /api/mini/repair/dashboard | GET | 获取维修员工作仪表盘（待处理缺陷、保养计划、到期提醒） | 需要认证 |
| /api/mini/repair/records | POST | 提交维修记录，含物料消耗登记与库存自动扣减 | 需要认证 |
| **管理后台-设备管理 /api/equipment** | | | |
| /api/equipment | GET | 获取设备全量列表 | 需要认证 |
| /api/equipment/{id} | GET | 获取设备详情，含关联的设备类型信息 | 需要认证 |
| /api/equipment/{id}/timeline | GET | 获取设备全生命周期时间线（巡检、维修、保养记录） | 需要认证 |
| **管理后台-看板统计 /api/dashboard** | | | |
| /api/dashboard/summary | GET | 获取管理员全局运营看板数据（待审批数、逾期数等） | 需要认证 |
| **管理后台-数据统计 /api/stats** | | | |
| /api/stats/maintenance | GET | 获取维修维度统计（月度趋势、缺陷分布、排名数据） | 需要认证 |
| /api/stats/defect | GET | 获取缺陷维度统计（月度趋势、严重程度分布、设备排名） | 需要认证 |
| /api/stats/material | GET | 获取物料消耗统计（消耗类型分布、物料排名、月度成本趋势） | 需要认证 |
| **管理后台-物料管理 /api** | | | |
| /api/materials | GET | 获取物料列表，支持关键词模糊搜索（名称/规格/单位） | 需要认证 |
| /api/material-usage | GET | 获取物料消耗明细列表，支持多维过滤查询 | 需要认证 |
| /api/purchase-plans | GET | 获取采购计划列表，含明细摘要信息 | 需要认证 |
| /api/purchase-plans | POST | 新建采购计划，编号自动生成（CG+时间戳），初始状态"待审批" | 需要认证 |
| **管理后台-综合管理 /api** | | | |
| /api/maintenance-plans | GET | 获取保养计划全量列表 | 需要认证 |
| /api/maintenance-records | GET | 获取维修记录全量列表 | 需要认证 |
| /api/inspections | GET | 获取巡检记录全量列表 | 需要认证 |
| /api/defects | GET | 获取缺陷记录全量列表 | 需要认证 |
| /api/users | GET | 获取用户列表 | 需要认证 |
| /api/users/{id} | PUT | 更新用户信息（角色、状态等） | 需要认证 |
| /api/roles | GET | 获取角色列表 | 需要认证 |
| **管理后台-审核管理 /api** | | | |
| /api/defects/audits | GET | 获取缺陷审核列表，支持按审核结果筛选 | 需要认证 |
| /api/defects/{id}/review | POST | 审核缺陷（通过/驳回），记录审核人与审核意见 | 需要认证 |
| /api/maintenance-plans/audits | GET | 获取保养计划审核列表，支持按计划状态筛选 | 需要认证 |
| /api/maintenance-plans/{id}/review | POST | 审核保养计划（通过/驳回），记录审核人与审核意见 | 需要认证 |
| /api/purchase-plans/audits | GET | 获取采购计划审核列表，支持按计划状态筛选 | 需要认证 |
| /api/purchase-plans/{id}/review | POST | 审核采购计划，通过后自动触发物料入库操作 | 需要认证 |
| **静态资源** | | | |
| /uploads/** | GET | 访问上传的静态文件（缺陷照片等） | 无需认证 |

## 5.X.3 JWT认证与路由拦截流程

系统采用JWT（JSON Web Token）实现完全无状态的用户认证与会话管理。图5-X展示了用户从登录到访问受保护路由的完整认证流程。

```mermaid
sequenceDiagram
    participant Client as 微信小程序客户端
    participant Filter as JwtAuthenticationFilter
    participant Auth as AuthController
    participant Provider as JwtTokenProvider
    participant Security as SecurityContext
    participant API as 业务Controller

    Note over Client,API: 登录阶段
    Client->>Auth: POST /api/auth/login (用户名+密码)
    Auth->>Provider: 验证用户凭证
    Provider-->>Auth: 生成JWT令牌 (HMAC-SHA256签名)
    Auth-->>Client: 返回令牌 + 用户信息 + 角色跳转路径

    Note over Client,API: 业务请求阶段
    Client->>Filter: 业务请求 (Header: Authorization Bearer <token>)
    Filter->>Filter: 从Authorization头提取Bearer令牌
    Filter->>Provider: 解析令牌，验证签名与过期时间
    alt 令牌有效
        Provider-->>Filter: 令牌验证通过，提取用户名
        Filter->>Security: 将用户身份设置到SecurityContext
        Security->>API: 认证通过，进入业务Controller
        API-->>Client: 返回业务数据
    else 令牌无效或缺失
        Provider-->>Filter: 令牌验证失败
        Filter->>Filter: 放行请求至Spring Security链
        Note over API: Spring Security返回401 Unauthorized
    end
```

路由拦截机制在Spring Security安全配置中实现。系统通过SecurityFilterChain定义如下规则：（1）登录接口`/api/auth/login`与登出接口`/api/auth/logout`允许匿名访问，无需携带令牌；（2）静态资源路径`/uploads/**`下的GET请求允许匿名访问，用于微信小程序加载缺陷现场照片；（3）所有OPTIONS预检请求允许匿名访问，确保CORS跨域机制正常工作；（4）除上述例外之外的一切请求均需通过JWT认证，未携带有效令牌的请求将被拦截并返回401状态码。

## 5.X.4 路由权限与角色对应

系统定义了三种角色：管理员（ADMIN）、巡检员（PATROL）与维修员（REPAIR）。不同角色对应不同的路由访问权限，系统通过前端路由守卫与后端JWT令牌中的角色信息双重保障路由安全。

**表5-X 角色路由权限对照表**

| 角色 | 可访问的前端页面 | 可调用的后端API模块 |
|------|----------------|-------------------|
| 管理员（ADMIN） | 管理员看板、设备管理、保养计划管理、维修记录管理、巡检记录管理、缺陷管理、用户管理、物料管理、物料消耗明细、采购计划管理、缺陷审核、计划审核、采购审核、数据统计 | 全部API接口 |
| 巡检员（PATROL） | 巡检员工作台、选择巡检设备、提交巡检记录、上报缺陷 | /api/mini/equipment/*、/api/mini/patrol/*、/api/auth/me |
| 维修员（REPAIR） | 维修员工作台、提交维修记录、登记物料消耗 | /api/mini/repair/*、/api/mini/equipment/*、/api/auth/me |

前端路由守卫在用户切换页面时检查当前登录用户的角色信息。若用户访问不属于其角色的页面，系统自动重定向至登录页或权限提示页。后端路由则通过Spring Security的授权机制，在JwtAuthenticationFilter完成令牌解析后将用户的角色信息注入SecurityContext，业务Controller可通过注入Authentication参数获取当前操作用户的角色并进行细粒度的权限判断。
