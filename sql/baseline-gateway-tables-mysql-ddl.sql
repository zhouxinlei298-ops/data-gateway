-- ============================================================
-- 文件：baseline-gateway-tables-mysql-ddl.sql
-- 类型：DDL（基线建表）
-- 说明：补齐 sql 目录缺失的历史建表语句，使本地/新环境初始化闭环。
--       覆盖本仓库代码强依赖、此前仅有 ALTER 脚本或完全无 DDL 的表：
--       sys_application_signature（V3签名，secret为AES-GCM加密存储，
--       启动需配置 apollo.data-gateway.signature.credential-crypto.secret-encryption-key）、
--       tenant_info / sys_transform_task / sys_api（唯一索引基表）、
--       sys_workflow_definition / sys_workflow_task_node / sys_workflow_trigger /
--       sys_workflow_edge（工作流路由与API引用保护依赖）。
-- 执行顺序：本脚本（内置唯一键，全新环境直接执行）；
--          存量库升级继续使用 tenant-info-unique-mysql-ddl.sql 与
--          transform-task-api-unique-mysql-ddl.sql 的 ALTER 语句。
-- 注意：列类型按实体与既有脚本惯例推断，生产环境执行前需 DBA 评审。
-- ============================================================

-- ---------------------------------------------------------------------
-- 1. 应用V3签名凭据（sys_application_signature）
--    读写链路：ApplicationSignatureCredentialSource 惰性读取；
--    secret 由 SignatureSecretCipher 加密（spark-gateway-secret-v1: 前缀）。
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_application_signature (
    id bigint NOT NULL COMMENT '主键ID',
    tenant_id varchar(64) DEFAULT NULL COMMENT '租户ID',
    app_id varchar(64) NOT NULL COMMENT '应用ID',
    sign_type varchar(32) NOT NULL DEFAULT 'SPARK' COMMENT '签名类型',
    sign_algorithm varchar(32) NOT NULL DEFAULT 'SPARK1-HMAC-SHA256' COMMENT '签名算法',
    app_key varchar(128) NOT NULL COMMENT '访问密钥ID',
    app_secret varchar(512) NOT NULL COMMENT '签名密钥（加密存储）',
    verify_sign tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否校验请求签名',
    add_sign tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否添加响应签名',
    algorithm_name varchar(64) DEFAULT NULL COMMENT '算法名称',
    key_version int NOT NULL DEFAULT 1 COMMENT '签名密钥版本',
    credential_state varchar(16) NOT NULL DEFAULT 'ACTIVE' COMMENT '凭据状态：ACTIVE/RETIRING/REVOKED/EXPIRED',
    enabled tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否允许验签',
    valid_from datetime(6) NOT NULL DEFAULT '1970-01-01 00:00:00' COMMENT '生效时间（UTC）',
    valid_until datetime(6) NOT NULL DEFAULT '9999-12-31 23:59:59' COMMENT '过期时间（UTC）',
    tenant_code varchar(64) DEFAULT NULL COMMENT '租户编码',
    created_at datetime(6) DEFAULT NULL COMMENT '创建时间',
    created_by varchar(64) DEFAULT NULL COMMENT '创建人',
    updated_at datetime(6) DEFAULT NULL COMMENT '更新时间',
    updated_by varchar(64) DEFAULT NULL COMMENT '更新人',
    PRIMARY KEY (id),
    UNIQUE KEY uk_app_signature (app_id, app_key, key_version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应用V3签名凭据';

-- ---------------------------------------------------------------------
-- 2. 租户信息（tenant_info）
--    读写链路：TenantInfoServiceImpl；登录租户上下文按 tenant_id 查询。
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tenant_info (
    id bigint NOT NULL COMMENT '主键ID',
    tenant_id varchar(64) NOT NULL COMMENT '租户ID',
    name varchar(128) NOT NULL COMMENT '名称',
    address varchar(255) DEFAULT NULL COMMENT '地址',
    access_url varchar(255) DEFAULT NULL COMMENT '访问地址',
    contact varchar(64) DEFAULT NULL COMMENT '联系人',
    email varchar(128) DEFAULT NULL COMMENT '邮箱',
    phone_number varchar(32) DEFAULT NULL COMMENT '手机号',
    expiration_date_time datetime DEFAULT NULL COMMENT '过期时间',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    created_at datetime DEFAULT NULL COMMENT '创建时间',
    updated_at datetime DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenant_info_tenant_id (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户信息';

-- ---------------------------------------------------------------------
-- 3. 数据转换任务（sys_transform_task）
--    读写链路：TransformTaskServiceImpl；taskId为任务实例与日志关联键。
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_transform_task (
    id bigint NOT NULL COMMENT '主键ID',
    tenant_id varchar(64) NOT NULL COMMENT '租户ID',
    task_id varchar(64) NOT NULL COMMENT '任务唯一标识（服务端生成）',
    task_name varchar(128) NOT NULL COMMENT '任务名称',
    source_app_id varchar(64) NOT NULL COMMENT '源应用ID',
    source_app_type varchar(64) DEFAULT NULL COMMENT '源应用类型',
    source_app_name varchar(128) DEFAULT NULL COMMENT '源应用名称',
    source_api_id bigint DEFAULT NULL COMMENT '源API主键',
    target_app_id varchar(64) NOT NULL COMMENT '目标应用ID',
    target_app_type varchar(64) DEFAULT NULL COMMENT '目标应用类型',
    target_app_name varchar(128) DEFAULT NULL COMMENT '目标应用名称',
    target_api_id bigint DEFAULT NULL COMMENT '目标API主键',
    source_model_code varchar(128) NOT NULL COMMENT '源模型编码',
    source_model_name varchar(128) DEFAULT NULL COMMENT '源模型名称',
    target_model_code varchar(128) NOT NULL COMMENT '目标模型编码',
    target_model_name varchar(128) DEFAULT NULL COMMENT '目标模型名称',
    target_param_rule_schema text COMMENT '目标入参规则（JSON）',
    request_transform tinyint(1) NOT NULL DEFAULT 0 COMMENT '请求数据转换：0-禁用，1-启用',
    request_mapping_id bigint DEFAULT NULL COMMENT '请求字段映射配置ID',
    request_should_re_encrypt tinyint(1) NOT NULL DEFAULT 0 COMMENT '目标请求是否重新加密',
    response_should_re_encrypt tinyint(1) NOT NULL DEFAULT 0 COMMENT '响应是否重新加密',
    response_transform tinyint(1) NOT NULL DEFAULT 0 COMMENT '响应数据转换：0-禁用，1-启用',
    response_mapping_id bigint DEFAULT NULL COMMENT '响应字段映射配置ID',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    max_retries int NOT NULL DEFAULT 0 COMMENT '最大重试次数',
    created_at datetime DEFAULT NULL COMMENT '创建时间',
    updated_at datetime DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_transform_task_id (task_id),
    UNIQUE KEY uk_transform_task_biz_key
        (tenant_id, source_app_id, source_model_code, target_app_id, target_model_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据转换任务';

-- ---------------------------------------------------------------------
-- 4. API接口定义（sys_api）
--    读写链路：ApiServiceImpl；数据面按 appId+modelCode 定位接口。
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_api (
    id bigint NOT NULL COMMENT '主键ID',
    tenant_id varchar(64) NOT NULL COMMENT '租户ID',
    app_id varchar(64) NOT NULL COMMENT '应用ID',
    app_type varchar(64) DEFAULT NULL COMMENT '应用类型',
    app_name varchar(128) DEFAULT NULL COMMENT '应用名称',
    model_code varchar(128) NOT NULL COMMENT '模型编码',
    api_name varchar(128) NOT NULL COMMENT '接口名称',
    api_path varchar(255) DEFAULT NULL COMMENT '接口路径',
    api_type varchar(32) DEFAULT NULL COMMENT '接口类型',
    api_role varchar(16) NOT NULL COMMENT '接口用途角色：SOURCE/TARGET',
    request_is_encrypted tinyint(1) DEFAULT NULL COMMENT '请求是否加密',
    response_is_encrypted tinyint(1) DEFAULT NULL COMMENT '响应是否加密',
    rpc_type varchar(32) DEFAULT NULL COMMENT 'RPC类型',
    request_method varchar(16) DEFAULT NULL COMMENT 'HTTP方法',
    request_format varchar(16) DEFAULT NULL COMMENT '请求格式',
    request_data_schema varchar(64) DEFAULT NULL COMMENT '请求数据结构：BODY/HEADER',
    response_result_schema varchar(64) DEFAULT NULL COMMENT '响应模型解析',
    response_data_schema varchar(64) DEFAULT NULL COMMENT '响应数据结构',
    auth_type int DEFAULT NULL COMMENT '认证类型',
    rate_limit int DEFAULT NULL COMMENT '限流阈值',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    description varchar(512) DEFAULT NULL COMMENT '描述',
    request_example text COMMENT '请求示例',
    response_example text COMMENT '响应示例',
    created_by varchar(64) DEFAULT NULL COMMENT '创建人',
    created_at datetime DEFAULT NULL COMMENT '创建时间',
    updated_by varchar(64) DEFAULT NULL COMMENT '更新人',
    updated_at datetime DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_api_app_model (tenant_id, app_id, model_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='API接口定义';

-- ---------------------------------------------------------------------
-- 5-8. 工作流定义/节点/触发器/连线
--    读写链路：WorkflowRuntimeRouteService 按 sourceModelCode/startModelCode
--    全局路由；ApiServiceImpl#isApiReferenced 引用保护依赖节点与触发器表。
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_workflow_definition (
    id bigint NOT NULL COMMENT '主键ID',
    workflow_key varchar(128) NOT NULL COMMENT '工作流编码',
    workflow_name varchar(128) NOT NULL COMMENT '工作流名称',
    biz_type varchar(64) DEFAULT NULL COMMENT '业务类型',
    version int NOT NULL DEFAULT 1 COMMENT '版本号',
    orchestration_enabled tinyint(1) NOT NULL DEFAULT 0 COMMENT '编排是否启用',
    status tinyint(1) NOT NULL DEFAULT 0 COMMENT '状态：0-禁用，1-启用',
    created_at datetime DEFAULT NULL COMMENT '创建时间',
    updated_at datetime DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_workflow_key_version (workflow_key, version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流定义';

CREATE TABLE IF NOT EXISTS sys_workflow_task_node (
    id bigint NOT NULL COMMENT '主键ID',
    workflow_id bigint NOT NULL COMMENT '工作流定义ID',
    node_key varchar(128) NOT NULL COMMENT '节点编码（模型编码）',
    node_name varchar(128) DEFAULT NULL COMMENT '节点名称',
    node_type varchar(32) NOT NULL DEFAULT 'MODEL' COMMENT '节点类型',
    source_model_code varchar(128) NOT NULL COMMENT '源模型编码',
    source_model_name varchar(128) DEFAULT NULL COMMENT '源模型名称',
    run_mode varchar(32) DEFAULT NULL COMMENT '运行模式',
    retry_policy varchar(255) DEFAULT NULL COMMENT '重试策略',
    timeout_seconds int DEFAULT NULL COMMENT '超时秒数',
    fail_strategy varchar(32) DEFAULT NULL COMMENT '失败策略',
    sort int NOT NULL DEFAULT 0 COMMENT '排序',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    created_at datetime DEFAULT NULL COMMENT '创建时间',
    updated_at datetime DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_workflow_node_model (source_model_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流任务节点';

CREATE TABLE IF NOT EXISTS sys_workflow_trigger (
    id bigint NOT NULL COMMENT '主键ID',
    workflow_id bigint NOT NULL COMMENT '工作流定义ID',
    trigger_type varchar(32) NOT NULL COMMENT '触发类型',
    start_model_code varchar(128) NOT NULL COMMENT '入口模型编码',
    trigger_node_key varchar(128) NOT NULL COMMENT '触发节点编码',
    business_key_code varchar(128) DEFAULT NULL COMMENT '业务键编码',
    business_key_name varchar(128) DEFAULT NULL COMMENT '业务键名称',
    business_key_expr text COMMENT '业务键表达式',
    business_object_name_code varchar(128) DEFAULT NULL COMMENT '业务对象名称编码',
    business_object_name varchar(128) DEFAULT NULL COMMENT '业务对象名称',
    business_object_name_expr text COMMENT '业务对象名称表达式',
    match_condition text COMMENT '匹配条件',
    priority int NOT NULL DEFAULT 0 COMMENT '优先级',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    created_at datetime DEFAULT NULL COMMENT '创建时间',
    updated_at datetime DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_workflow_trigger_model (start_model_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流触发器';

CREATE TABLE IF NOT EXISTS sys_workflow_edge (
    id bigint NOT NULL COMMENT '主键ID',
    workflow_id bigint NOT NULL COMMENT '工作流定义ID',
    from_node_key varchar(128) NOT NULL COMMENT '起始节点编码',
    to_node_key varchar(128) NOT NULL COMMENT '目标节点编码',
    condition_expr text COMMENT '条件表达式',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    created_at datetime DEFAULT NULL COMMENT '创建时间',
    updated_at datetime DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_workflow_edge_workflow (workflow_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流连线';
