# ER 关系图

```
                         +----------+              +--------+
                         |   ROLE   |<------------>|  USER  |
                         |----------|    1:N      |--------|
                         | id (PK)  |             | id (PK)|
                         |role_name |             |username|
                         +----------+             | role  |
                                                  | ...   |
                                                  +--------+
                                                       |
         +---------+    +----------------+     +-----------------+
         |  TYPE   |    |   EQUIPMENT    |---->|   INSPECTION    |
         |---------|    |----------------| 1:N |-----------------|
         | id (PK) |----| type_id (FK)  |     | equip_id  (FK)  |
         | name    | 1:N| id (PK)       |     | inspector (FK)  |
         +---------+    | code     (UK)  |     | inspection_time|
                        | name          |     | result          |
                        +----------------+     +-----------------+
                              ^                      |
                              | 1:N                  | 0|1:N
                              |                      v
                         +-------------+        +-----------------+
                         |    DEFECT   |<------>|MAINTENANCE_RECORD
                         |-------------|   1:N |-----------------|
                         | equip_id    |        | plan_id    (FK)|
                         | patrol_id   |        | defect_id  (FK)|
                         | review_id   |        | equip_id   (FK)|
                         | repair_id   |        | record_type    |
                         | status      |        | maintenance_time|
                         +-------------+        | maintenance_user|
                                                +-----------------+
                                                      |
                                                      | 1:N
                                                      v
                         +--------+    +-------------------+
                         |MATERIAL|    |   MATERIAL_USAGE  |
                         |--------|    |-------------------|
                         | id (PK)|<---| material_id   (FK)|
                         | name   |    | record_id     (FK)|
                         | stock  |    | equip_id      (FK)|
                         +--------+    | quantity          |
                                       +-------------------+
                                              ^ ^ ^
                                              | | |
                                              | | +-- PURCHASE_PLAN_ITEM
                                              | |
                              +---------------+ |
                              v                 v
                    +--------------------+ +--------+
                    |  PURCHASE_PLAN     | |  USER  |
                    |--------------------| |--------|
                    | id (PK)            | | id(PK)|
                    | code         (UK)  |-+-------+
                    | equip_id      (FK)|    1:N
                    | creator_id    (FK)|
                    | review_user_id(FK)|
                    +--------------------+

                    +-----------------------+
                    |   APPROVAL_RECORD     |  (polymorphic)
                    |-----------------------|
                    | business_type         |  DEFECT / MAINTENANCE_PLAN / PURCHASE_PLAN
                    | business_id           |
                    | approver_id      (FK) |-----> USER
                    | result                |
                    | comment               |
                    +-----------------------+
```

## 关联关系速查

```
表名                直接关联表                              关联说明
--------------------------------------------------------------------------------
user                role                          用户所属角色
                    inspection                    巡检员
                    defect (x3)                   上报人 / 审核人 / 维修人
                    maintenance_plan (x2)          创建人 / 审核人
                    maintenance_record             维修人员
                    purchase_plan (x2)             创建人 / 审核人
                    approval_record                审批人

role                user                          角色包含的用户

equipment_type      equipment                     设备所属类型

equipment           inspection                    被巡检
                    defect                        产生缺陷
                    maintenance_plan              制定保养计划
                    maintenance_record            维修记录
                    material_usage                消耗物料
                    purchase_plan                 配套采购

inspection          equipment                     被巡检设备
                    inspector (user)              巡检员
                    defect                        异常上报为缺陷

defect              equipment                     关联设备
                    inspection                    来源巡检（可选）
                    patrol_user (user)            上报人
                    review_user (user)           审核人
                    repair_user (user)           维修人
                    maintenance_record            维修工单

maintenance_plan    equipment                     关联设备
                    creator (user)                创建人
                    review_user (user)           审核人
                    maintenance_record            计划执行记录

maintenance_record  maintenance_plan               关联保养计划（可选）
                    defect                        关联缺陷工单（可选）
                    equipment                     维修设备
                    maintenance_user (user)       维修人员
                    material_usage                物料消耗明细

material            material_usage                被消耗
                    purchase_plan_item            采购清单

material_usage      maintenance_record             关联维修记录
                    equipment                     消耗设备
                    material                      消耗物料

purchase_plan       equipment                     配套设备
                    creator (user)                创建人
                    review_user (user)           审核人
                    purchase_plan_item            采购明细

purchase_plan_item  purchase_plan                  所属采购计划
                    material                      关联物料（可选）
```