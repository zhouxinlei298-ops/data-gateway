-- =====================================================================
-- 文件：gateway-full-idempotent-mysql-ddl.sql
-- 类型：DDL（全量幂等基线，sql/ 目录唯一权威脚本）
-- 适用：MySQL 5.7 / 8.x（语法均兼容；5.7 与 8.4 双版本实测验证）
--
-- 用途：
--   把网关全部结构变更合成为一个「可重复执行」脚本，解决多环境间 DDL
--   应用状态不一致（已执行过 / 版本没对齐）时重复执行报错的问题：
--   - 全新环境：一次执行完成初始化；
--   - 已执行过 / 部分执行过的环境：重复执行自动跳过已应用项，不产生任何报错。
--   本文件已并入原 sdk-sign / sms-config / tenant-signature(-dml) /
--   tenant-info-unique / transform-task-api-unique /
--   signature-credential-management 各脚本的内容，上述文件已删除。
--
-- 幂等机制：
--   - 建表：CREATE TABLE IF NOT EXISTS；
--   - 补列 / 补索引：先查 information_schema.columns / statistics 判断是否已存在，
--     不存在才通过 PREPARE/EXECUTE 执行动态 ALTER（MySQL 5.7/8.x 均不支持
--     ADD COLUMN / CREATE INDEX 的 IF NOT EXISTS 语法，故采用此模式）；
--   - 种子数据：无（租户签名 AK/SK 由运维启用前登记，见 tenant-signature 段注释）。
--
-- MySQL 5.7 额外前提（重要）：
--   uk_transform_task_biz_key 五列 utf8mb4 合计约 1792 字节，要求
--   innodb_large_prefix=ON 且 ROW_FORMAT=DYNAMIC（5.7 默认即满足），
--   否则 767 字节限制会导致该索引创建失败；如遇限制可改列前缀索引，
--   或确认各环境参数：SHOW VARIABLES LIKE 'innodb_large_prefix';
--   SHOW GLOBAL VARIABLES LIKE 'innodb_default_row_format';
--
-- 覆盖范围：
--   1. 基线建表 12 张（CREATE TABLE IF NOT EXISTS，内置唯一键）：
--      sys_application_signature（V3签名凭据，secret AES-GCM 加密存储，启动需配置
--        apollo.data-gateway.signature.credential-crypto.secret-encryption-key）、
--      tenant_info、sys_transform_task、sys_api（唯一索引基表）、
--      sys_workflow_definition / sys_workflow_task_node / sys_workflow_trigger /
--      sys_workflow_edge（工作流路由与 API 引用保护依赖）、
--      sys_sms_config / sys_sms_template / sys_tenant_sms_config（租户短信）、
--      sys_tenant_signature（租户签名）；
--   2. sys_application_signature 签名凭据扩展列（key_version / credential_state /
--      enabled / valid_from / valid_until，存量库逐列补齐）；
--   3. 唯一性兜底索引（存量库补建，新建表已内置自动跳过）：
--      uk_tenant_info_tenant_id（租户ID防重，终结校验与INSERT并发竞态）；
--      uk_transform_task_biz_key（转换任务四元组业务键防重）；
--      uk_api_app_model（API 应用+模型编码防重）。
--
-- 执行方式：
--   mysql -h <host> -u <user> -p <目标库> < gateway-full-idempotent-mysql-ddl.sql
--   （需先 USE 目标库或以库名为参数；脚本内全部按 DATABASE() 当前库解析）
--
-- 执行前提（重要）：
--   存量库创建唯一索引前，先确认无重复数据，否则索引创建失败。排查语句：
--   -- SELECT tenant_id, COUNT(*) FROM tenant_info GROUP BY tenant_id HAVING COUNT(*) > 1;
--   -- SELECT tenant_id, source_app_id, source_model_code, target_app_id, target_model_code,
--   --        COUNT(*) FROM sys_transform_task
--   --  GROUP BY tenant_id, source_app_id, source_model_code, target_app_id, target_model_code
--   -- HAVING COUNT(*) > 1;
--   -- SELECT tenant_id, app_id, model_code, COUNT(*) FROM sys_api
--   --  GROUP BY tenant_id, app_id, model_code HAVING COUNT(*) > 1;
--   若存在重复行需先人工合并/清理。
-- =====================================================================

SET NAMES utf8mb4;

-- =====================================================================
-- 1. 基线建表（IF NOT EXISTS，全新库执行即建，存量库自动跳过）
-- =====================================================================

-- 1.1 应用V3签名凭据（sys_application_signature）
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

-- 1.2 租户信息（tenant_info）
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
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户信息';

-- 1.3 数据转换任务（sys_transform_task）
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
    UNIQUE KEY uk_transform_task_id (task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据转换任务';

-- 1.4 API接口定义（sys_api）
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
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='API接口定义';

-- 1.5 工作流定义（sys_workflow_definition）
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

-- 1.6 工作流任务节点（sys_workflow_task_node）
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

-- 1.7 工作流触发器（sys_workflow_trigger）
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

-- 1.8 工作流连线（sys_workflow_edge）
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

-- 1.9 短信配置（sys_sms_config）
CREATE TABLE IF NOT EXISTS sys_sms_config (
    id bigint NOT NULL COMMENT '主键ID',
    config_code varchar(64) NOT NULL COMMENT '短信配置编码',
    config_name varchar(128) NOT NULL COMMENT '短信配置名称',
    provider varchar(20) NOT NULL COMMENT '短信厂商：ALIYUN,TENCENT',
    sign_name varchar(64) NOT NULL COMMENT '短信签名',
    access_key_id varchar(128) NOT NULL COMMENT '访问密钥ID',
    access_key_secret varchar(256) NOT NULL COMMENT '访问密钥Secret',
    sdk_app_id varchar(64) DEFAULT NULL COMMENT '腾讯云短信应用ID（SmsSdkAppId，非网关业务appId）',
    region varchar(64) DEFAULT NULL COMMENT '地域',
    endpoint varchar(255) DEFAULT NULL COMMENT '接入端点',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    config_version bigint NOT NULL DEFAULT 1 COMMENT '配置版本，用于缓存失效',
    remark varchar(500) DEFAULT NULL COMMENT '备注',
    created_by varchar(64) DEFAULT NULL COMMENT '创建人',
    created_at datetime DEFAULT NULL COMMENT '创建时间',
    updated_by varchar(64) DEFAULT NULL COMMENT '更新人',
    updated_at datetime DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sms_config_code (config_code),
    KEY idx_sms_config_status (status, provider)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='短信配置';

-- 1.10 短信模板配置（sys_sms_template）
CREATE TABLE IF NOT EXISTS sys_sms_template (
    id bigint NOT NULL COMMENT '主键ID',
    sms_config_id bigint NOT NULL COMMENT '短信配置ID',
    template_code varchar(64) NOT NULL COMMENT '业务模板编码，对应SmsTemplateEnum枚举名',
    template_name varchar(128) NOT NULL COMMENT '模板名称',
    provider_template_id varchar(128) NOT NULL COMMENT '云厂商模板ID',
    content_template text NOT NULL COMMENT '内容模板',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    remark varchar(500) DEFAULT NULL COMMENT '备注',
    created_by varchar(64) DEFAULT NULL COMMENT '创建人',
    created_at datetime DEFAULT NULL COMMENT '创建时间',
    updated_by varchar(64) DEFAULT NULL COMMENT '更新人',
    updated_at datetime DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sms_template_config_code (sms_config_id, template_code),
    KEY idx_sms_template_config_status (sms_config_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='短信模板配置';

-- 1.11 租户短信配置挂载（sys_tenant_sms_config）
CREATE TABLE IF NOT EXISTS sys_tenant_sms_config (
    id bigint NOT NULL COMMENT '主键ID',
    tenant_id varchar(64) NOT NULL COMMENT '租户ID',
    sms_config_id bigint NOT NULL COMMENT '短信配置ID',
    is_default tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否默认配置：0-否，1-是',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    mounted_by varchar(64) DEFAULT NULL COMMENT '挂载人',
    mounted_at datetime DEFAULT NULL COMMENT '挂载时间',
    created_by varchar(64) DEFAULT NULL COMMENT '创建人',
    created_at datetime DEFAULT NULL COMMENT '创建时间',
    updated_by varchar(64) DEFAULT NULL COMMENT '更新人',
    updated_at datetime DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenant_sms_config (tenant_id, sms_config_id),
    KEY idx_tenant_sms_config_resolve (tenant_id, status, is_default),
    KEY idx_tenant_sms_config_config (sms_config_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户短信配置挂载';

-- 1.12 租户签名（sys_tenant_signature）
--      每租户保留一行，删除后恢复原行；禁用和删除均拒绝发送。
--      启用签名前由运维登记租户独立 AK/SK（SK 至少 32 字节），无预置数据。
CREATE TABLE IF NOT EXISTS sys_tenant_signature (
    id bigint NOT NULL COMMENT '主键ID',
    tenant_id varchar(64) NOT NULL COMMENT '租户ID',
    access_key_id varchar(128) NOT NULL COMMENT '访问密钥ID',
    access_key_secret varchar(256) NOT NULL COMMENT '签名密钥',
    sign_algorithm varchar(32) NOT NULL DEFAULT 'SPARK1-HMAC-SHA256' COMMENT '签名算法',
    key_version int NOT NULL DEFAULT 1 COMMENT '密钥版本',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '启用状态',
    is_delete tinyint(1) NOT NULL DEFAULT 0 COMMENT '删除标识',
    created_by varchar(64) DEFAULT NULL COMMENT '创建人',
    created_at datetime DEFAULT NULL COMMENT '创建时间',
    updated_by varchar(64) DEFAULT NULL COMMENT '更新人',
    updated_at datetime DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenant_signature (tenant_id),
    UNIQUE KEY uk_tenant_access_key (access_key_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户签名';

-- =====================================================================
-- 2. 唯一性兜底索引（存量库补建；新建表已内置，检测后自动跳过）
--    创建前请先排查存量重复数据（排查语句见文件头「执行前提」注释）。
-- =====================================================================

-- 2.1 tenant_info：租户ID唯一（防同名租户重复创建后被级联误删）
SET @idx_exists := (
    SELECT COUNT(*)
      FROM information_schema.statistics
     WHERE table_schema = DATABASE()
       AND table_name = 'tenant_info'
       AND index_name = 'uk_tenant_info_tenant_id'
);
SET @ddl := IF(@idx_exists = 0,
    'ALTER TABLE tenant_info ADD UNIQUE KEY uk_tenant_info_tenant_id (tenant_id)',
    'SELECT ''[skip] tenant_info.uk_tenant_info_tenant_id 已存在'' AS idempotent_log');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2.2 sys_transform_task：四元组业务键唯一（防重复任务导致下游重复推送）
SET @idx_exists := (
    SELECT COUNT(*)
      FROM information_schema.statistics
     WHERE table_schema = DATABASE()
       AND table_name = 'sys_transform_task'
       AND index_name = 'uk_transform_task_biz_key'
);
SET @ddl := IF(@idx_exists = 0,
    'ALTER TABLE sys_transform_task ADD UNIQUE KEY uk_transform_task_biz_key (tenant_id, source_app_id, source_model_code, target_app_id, target_model_code)',
    'SELECT ''[skip] sys_transform_task.uk_transform_task_biz_key 已存在'' AS idempotent_log');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2.3 sys_api：应用+模型编码唯一（防重复API导致 getApiByModelCode 随机命中）
SET @idx_exists := (
    SELECT COUNT(*)
      FROM information_schema.statistics
     WHERE table_schema = DATABASE()
       AND table_name = 'sys_api'
       AND index_name = 'uk_api_app_model'
);
SET @ddl := IF(@idx_exists = 0,
    'ALTER TABLE sys_api ADD UNIQUE KEY uk_api_app_model (tenant_id, app_id, model_code)',
    'SELECT ''[skip] sys_api.uk_api_app_model 已存在'' AS idempotent_log');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- =====================================================================
-- 3. sys_application_signature 签名凭据扩展列（存量库逐列补齐；
--    新建表已内置，检测后自动跳过。逐列拆分规避同语句 AFTER 引用限制）
-- =====================================================================

-- 3.0 key_version（原 sdk-sign-mysql-ddl.sql 的变更，新建表已内置）
SET @col_exists := (
    SELECT COUNT(*)
      FROM information_schema.columns
     WHERE table_schema = DATABASE()
       AND table_name = 'sys_application_signature'
       AND column_name = 'key_version'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE sys_application_signature ADD COLUMN key_version INT NOT NULL DEFAULT 1 COMMENT ''签名密钥版本'' AFTER algorithm_name',
    'SELECT ''[skip] key_version 已存在'' AS idempotent_log');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3.1 credential_state
SET @col_exists := (
    SELECT COUNT(*)
      FROM information_schema.columns
     WHERE table_schema = DATABASE()
       AND table_name = 'sys_application_signature'
       AND column_name = 'credential_state'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE sys_application_signature ADD COLUMN credential_state VARCHAR(16) NOT NULL DEFAULT ''ACTIVE'' COMMENT ''凭据状态：ACTIVE/RETIRING/REVOKED/EXPIRED'' AFTER key_version',
    'SELECT ''[skip] credential_state 已存在'' AS idempotent_log');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3.2 enabled
SET @col_exists := (
    SELECT COUNT(*)
      FROM information_schema.columns
     WHERE table_schema = DATABASE()
       AND table_name = 'sys_application_signature'
       AND column_name = 'enabled'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE sys_application_signature ADD COLUMN enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT ''是否允许验签'' AFTER credential_state',
    'SELECT ''[skip] enabled 已存在'' AS idempotent_log');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3.3 valid_from
SET @col_exists := (
    SELECT COUNT(*)
      FROM information_schema.columns
     WHERE table_schema = DATABASE()
       AND table_name = 'sys_application_signature'
       AND column_name = 'valid_from'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE sys_application_signature ADD COLUMN valid_from DATETIME(6) NOT NULL DEFAULT ''1970-01-01 00:00:00'' COMMENT ''生效时间（UTC）'' AFTER enabled',
    'SELECT ''[skip] valid_from 已存在'' AS idempotent_log');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3.4 valid_until
SET @col_exists := (
    SELECT COUNT(*)
      FROM information_schema.columns
     WHERE table_schema = DATABASE()
       AND table_name = 'sys_application_signature'
       AND column_name = 'valid_until'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE sys_application_signature ADD COLUMN valid_until DATETIME(6) NOT NULL DEFAULT ''9999-12-31 23:59:59'' COMMENT ''过期时间（UTC）'' AFTER valid_from',
    'SELECT ''[skip] valid_until 已存在'' AS idempotent_log');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- =====================================================================
-- 执行完毕。各步骤的执行/跳过情况以 [skip] 前缀的 idempotent_log 输出为准；
-- 可重复执行，任意中间状态（全新/部分应用/已全部应用）均安全。
-- =====================================================================
