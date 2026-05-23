erDiagram
    ROLE ||--o{ USER : "1:N"
    USER ||--o{ INSPECTION : "1:N"
    USER ||--o{ DEFECT : "上报 1:N"
    USER ||--o{ DEFECT : "审核 1:N"
    USER ||--o{ DEFECT : "维修 1:N"
    USER ||--o{ MAINTENANCE_PLAN : "制定 1:N"
    USER ||--o{ MAINTENANCE_PLAN : "审核 1:N"
    USER ||--o{ MAINTENANCE_RECORD : "1:N"
    USER ||--o{ PURCHASE_PLAN : "创建 1:N"
    USER ||--o{ PURCHASE_PLAN : "审核 1:N"
    USER ||--o{ APPROVAL_RECORD : "1:N"

    EQUIPMENT_TYPE ||--o{ EQUIPMENT : "1:N"

    EQUIPMENT ||--o{ INSPECTION : "1:N"
    EQUIPMENT ||--o{ DEFECT : "1:N"
    EQUIPMENT ||--o{ MAINTENANCE_PLAN : "1:N"
    EQUIPMENT ||--o{ MAINTENANCE_RECORD : "1:N"
    EQUIPMENT ||--o{ MATERIAL_USAGE : "1:N"
    EQUIPMENT ||--o{ PURCHASE_PLAN : "1:N"

    INSPECTION ||--o| DEFECT : "0|1 : N"
    MAINTENANCE_PLAN ||--o{ MAINTENANCE_RECORD : "1:N"
    DEFECT ||--o{ MAINTENANCE_RECORD : "1:N"
    MAINTENANCE_RECORD ||--o{ MATERIAL_USAGE : "1:N"
    PURCHASE_PLAN ||--o{ PURCHASE_PLAN_ITEM : "1:N"
    MATERIAL ||--o{ PURCHASE_PLAN_ITEM : "1:N"
    MATERIAL ||--o{ MATERIAL_USAGE : "1:N"

    USER {
        bigint id PK
        varchar username UK
        varchar password
        varchar real_name
        varchar phone
        bigint role_id FK
        varchar status
        datetime create_time
    }

    ROLE {
        bigint id PK
        varchar role_name UK
        varchar role_desc
    }

    EQUIPMENT_TYPE {
        bigint id PK
        varchar name UK
        varchar description
    }

    EQUIPMENT {
        bigint id PK
        varchar code UK
        varchar name
        bigint type_id FK
        varchar model
        varchar manufacturer
        varchar location
        varchar status
        date service_date
        date last_maintain_date
        date next_maintain_date
        int maintain_cycle_weeks
    }

    INSPECTION {
        bigint id PK
        bigint equip_id FK
        bigint inspector_id FK
        datetime inspection_time
        varchar result
        varchar remark
    }

    DEFECT {
        bigint id PK
        bigint equip_id FK
        bigint inspection_id FK "optional"
        text defect_desc
        varchar severity
        varchar image_url
        varchar status
        bigint patrol_user_id FK
        bigint review_user_id FK
        varchar review_result
        datetime review_time
        bigint repair_user_id FK
        datetime report_time
        datetime finish_time
    }

    MAINTENANCE_PLAN {
        bigint id PK
        varchar plan_no UK
        bigint equip_id FK
        varchar plan_type
        varchar title
        text content
        date start_time
        date end_time
        varchar plan_status
        bigint creator_id FK
        bigint review_user_id FK
        varchar review_result
        datetime review_time
        datetime create_time
    }

    MAINTENANCE_RECORD {
        bigint id PK
        bigint plan_id FK "optional"
        bigint defect_id FK "optional"
        bigint equip_id FK
        varchar record_type
        datetime maintenance_time
        bigint maintenance_user FK
        text maintenance_desc
        varchar result
        datetime create_time
    }

    MATERIAL {
        bigint id PK
        varchar name
        varchar specification
        varchar unit
        decimal stock
        decimal price
        varchar status
    }

    MATERIAL_USAGE {
        bigint id PK
        bigint record_id FK
        bigint equip_id FK
        bigint material_id FK
        decimal quantity
        decimal price
        decimal total
        varchar usage_type
        datetime create_time
    }

    PURCHASE_PLAN {
        bigint id PK
        varchar plan_no UK
        bigint equip_id FK
        varchar title
        varchar plan_status
        bigint creator_id FK
        bigint review_user_id FK
        varchar review_result
        datetime review_time
        datetime create_time
    }

    PURCHASE_PLAN_ITEM {
        bigint id PK
        bigint purchase_plan_id FK
        bigint material_id FK "optional"
        varchar item_name
        decimal quantity
        decimal price
        decimal total
    }

    APPROVAL_RECORD {
        bigint id PK
        varchar business_type
        long business_id
        bigint approver_id FK
        varchar result
        varchar comment
        datetime approve_time
    }
