-- ============================================================
-- 文件：master-mysql-ddl.sql
-- 分支：master  |  数据库：MySQL  |  类型：DDL
-- 说明：统一 DDL 脚本，合并 data-gateway/sql 下历史分散 DDL。
-- 执行顺序：1. master-mysql-ddl.sql -> 2. master-mysql-dml.sql -> 3. master-mysql-post-dml.sql
-- ============================================================


-- ============================================================
-- 1. 模型表改名与模型租户范围表
-- 来源：feat-model-scope-mysql-ddl.sql

-- ============================================================
-- Part 1：旧模型表改名（首次执行）
-- ============================================================

RENAME TABLE sys_api_model TO sys_model;
RENAME TABLE sys_api_model_data TO sys_model_data;

ALTER TABLE sys_model COMMENT = '模型';
ALTER TABLE sys_model_data COMMENT = '模型数据';

-- 如果已按早期方案创建过旧 scope 表，则手工执行以下改名；否则跳过。
-- RENAME TABLE sys_api_model_tenant_scope TO sys_model_scope;
-- RENAME TABLE sys_api_model_data_tenant_scope TO sys_model_data_scope;


-- ============================================================
-- Part 2：新增 scope 表（旧 scope 表已改名时，本段会自动跳过建表）
-- ============================================================

CREATE TABLE IF NOT EXISTS sys_model_scope (
    id bigint NOT NULL COMMENT '主键ID',
    model_id bigint NOT NULL COMMENT '模型ID',
    tenant_id varchar(64) NOT NULL COMMENT '租户ID',
    tenant_name varchar(100) NOT NULL DEFAULT '' COMMENT '租户名称',
    created_by varchar(64) NULL COMMENT '创建人',
    created_at datetime NULL COMMENT '创建时间',
    updated_by varchar(64) NULL COMMENT '更新人',
    updated_at datetime NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_model_scope_model_tenant (model_id, tenant_id),
    KEY idx_sys_model_scope_tenant (tenant_id),
    KEY idx_sys_model_scope_model (model_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='模型租户范围';

CREATE TABLE IF NOT EXISTS sys_model_data_scope (
    id bigint NOT NULL COMMENT '主键ID',
    model_data_id bigint NOT NULL COMMENT '模型数据ID',
    model_id bigint NOT NULL COMMENT '模型ID',
    tenant_id varchar(64) NOT NULL COMMENT '租户ID',
    tenant_name varchar(100) NOT NULL DEFAULT '' COMMENT '租户名称',
    created_by varchar(64) NULL COMMENT '创建人',
    created_at datetime NULL COMMENT '创建时间',
    updated_by varchar(64) NULL COMMENT '更新人',
    updated_at datetime NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_model_data_scope_data_tenant (model_data_id, tenant_id),
    KEY idx_sys_model_data_scope_tenant (tenant_id),
    KEY idx_sys_model_data_scope_model (model_id),
    KEY idx_sys_model_data_scope_data (model_data_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='模型数据租户范围';


-- ============================================================
-- 2. 字段映射与映射规则/模板表结构
-- 来源：feat-basic-mapping-mysql-ddl.sql

-- ============================================================
-- Part 1：建表 + 加列（第 1 步执行）
-- ============================================================

-- 来源：2026-06-10-field-mapping-mode.sql
-- 字段映射表新增取值模式相关列
ALTER TABLE sys_field_mapping
    ADD COLUMN mapping_mode varchar(32) NOT NULL DEFAULT 'SOURCE_VALUE' COMMENT '字段映射取值模式：SOURCE_VALUE、STATIC_VALUE、VALUE_MAPPING、ADVANCED' AFTER target_field_id,
    ADD COLUMN static_value varchar(512) NULL COMMENT '固定值映射取值' AFTER mapping_mode,
    ADD COLUMN transform_expr text NULL COMMENT '转换表达式/扩展映射规则JSON' AFTER static_value;

ALTER TABLE sys_field_mapping
    ADD COLUMN value_mapping_id bigint NULL COMMENT '值映射规则ID' AFTER static_value;

-- 来源：2026-06-11-mapping-rule.sql
-- 映射通用规则表
CREATE TABLE sys_mapping_rule (
    id bigint NOT NULL COMMENT '主键ID',
    rule_code varchar(64) NOT NULL COMMENT '规则编码',
    rule_name varchar(128) NOT NULL COMMENT '规则名称',
    rule_type varchar(32) NOT NULL COMMENT '规则类型：DEFAULT、CONDITION、COMPOSE、TYPE_CONVERSION',
    source_template_id bigint NULL COMMENT '来源模板ID',
    rule_config text NOT NULL COMMENT '规则配置JSON',
    template_params text NULL COMMENT '规则模板参数JSON',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    created_by varchar(64) NULL COMMENT '创建人',
    created_at datetime NULL COMMENT '创建时间',
    updated_by varchar(64) NULL COMMENT '更新人',
    updated_at datetime NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_rule_code (rule_code)
) COMMENT='映射通用规则表';

-- 字段映射表新增四类规则 ID 列
ALTER TABLE sys_field_mapping
    ADD COLUMN default_rule_id bigint NULL COMMENT '默认值规则ID' AFTER value_mapping_id,
    ADD COLUMN condition_rule_id bigint NULL COMMENT '条件映射规则ID' AFTER default_rule_id,
    ADD COLUMN compose_rule_id bigint NULL COMMENT '字段合成规则ID' AFTER condition_rule_id,
    ADD COLUMN type_conversion_rule_id bigint NULL COMMENT '类型转换规则ID' AFTER compose_rule_id;

-- 来源：2026-06-12-mapping-rule-template.sql
-- 映射规则模板表
CREATE TABLE sys_mapping_rule_template (
    id bigint NOT NULL COMMENT '主键ID',
    template_code varchar(100) NOT NULL COMMENT '模板编码',
    template_name varchar(100) NOT NULL COMMENT '模板名称',
    rule_type varchar(50) NOT NULL COMMENT '规则类型：DEFAULT/CONDITION/COMPOSE/TYPE_CONVERSION',
    rule_config text NOT NULL COMMENT '规则配置JSON，支持 ${参数名} 占位符',
    template_params text NULL COMMENT '模板参数JSON数组',
    sort int NOT NULL DEFAULT 0 COMMENT '排序',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：1启用，0禁用',
    remark varchar(500) NULL COMMENT '备注',
    created_by varchar(64) NULL COMMENT '创建人',
    created_at datetime NULL COMMENT '创建时间',
    updated_by varchar(64) NULL COMMENT '更新人',
    updated_at datetime NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_mapping_rule_template_code (template_code),
    KEY idx_mapping_rule_template_type_status_sort (rule_type, status, sort)
) COMMENT='映射规则模板表';

-- ============================================================
-- 3. 工作流表结构
-- 来源：feat-basic-workflow-mysql-ddl.sql

CREATE TABLE IF NOT EXISTS sys_workflow_definition (
  id bigint NOT NULL COMMENT '主键ID',
  workflow_key varchar(128) NOT NULL COMMENT '工作流唯一标识',
  workflow_name varchar(255) NOT NULL COMMENT '工作流名称',
  biz_type varchar(64) DEFAULT NULL COMMENT '业务类型',
  version int NOT NULL DEFAULT 1 COMMENT '工作流版本',
  orchestration_enabled tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否启用编排连线',
  status tinyint(1) NOT NULL DEFAULT 0 COMMENT '状态：0-禁用，1-启用',
  created_at datetime DEFAULT NULL COMMENT '创建时间',
  updated_at datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_workflow_definition_key (workflow_key, version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流定义';

CREATE TABLE IF NOT EXISTS sys_workflow_trigger (
  id bigint NOT NULL COMMENT '主键ID',
  workflow_id bigint NOT NULL COMMENT '工作流ID',
  trigger_type varchar(32) NOT NULL COMMENT '触发类型：MODEL/EVENT/MANUAL',
  start_model_code varchar(128) DEFAULT NULL COMMENT '开始节点模型编码',
  trigger_node_key varchar(128) NOT NULL COMMENT '开始节点编码',
  business_key_code varchar(64) NOT NULL COMMENT '业务标识编码',
  business_key_name varchar(128) NOT NULL COMMENT '业务标识名称',
  business_key_expr varchar(255) NOT NULL COMMENT '业务标识取值表达式',
  business_object_name_code varchar(64) DEFAULT NULL COMMENT '业务对象名称编码',
  business_object_name varchar(128) DEFAULT NULL COMMENT '业务对象名称',
  business_object_name_expr varchar(255) DEFAULT NULL COMMENT '业务对象名称取值表达式',
  match_condition text DEFAULT NULL COMMENT '匹配条件',
  priority int NOT NULL DEFAULT 0 COMMENT '优先级',
  status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  created_at datetime DEFAULT NULL COMMENT '创建时间',
  updated_at datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_workflow_trigger_workflow (workflow_id),
  KEY idx_workflow_trigger_start_model (start_model_code, status),
  KEY idx_workflow_trigger_model (start_model_code, trigger_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流触发规则';

CREATE TABLE IF NOT EXISTS sys_workflow_task_node (
  id bigint NOT NULL COMMENT '主键ID',
  workflow_id bigint NOT NULL COMMENT '工作流ID',
  node_key varchar(128) NOT NULL COMMENT '节点编码',
  node_name varchar(255) NOT NULL COMMENT '节点名称',
  node_type varchar(32) NOT NULL COMMENT '节点类型：START/TASK/GATEWAY/END',
  source_model_code varchar(128) DEFAULT NULL COMMENT '源模型编码',
  source_model_name varchar(255) DEFAULT NULL COMMENT '源模型名称',
  run_mode varchar(32) DEFAULT 'SYNC' COMMENT '运行模式：SYNC/ASYNC',
  retry_policy text DEFAULT NULL COMMENT '重试策略JSON',
  timeout_seconds int DEFAULT NULL COMMENT '超时时间，单位秒',
  fail_strategy varchar(32) DEFAULT 'CONTINUE' COMMENT '失败策略：STOP/CONTINUE（默认 CONTINUE）',
  sort int NOT NULL DEFAULT 0 COMMENT '排序',
  status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  created_at datetime DEFAULT NULL COMMENT '创建时间',
  updated_at datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_workflow_node_key (workflow_id, node_key),
  KEY idx_workflow_node_workflow (workflow_id, status),
  KEY idx_workflow_node_model (source_model_code, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流任务节点定义';

CREATE TABLE IF NOT EXISTS sys_workflow_edge (
  id bigint NOT NULL COMMENT '主键ID',
  workflow_id bigint NOT NULL COMMENT '工作流ID',
  from_node_key varchar(128) NOT NULL COMMENT '起始节点编码',
  to_node_key varchar(128) NOT NULL COMMENT '目标节点编码',
  condition_expr varchar(512) DEFAULT NULL COMMENT '条件表达式',
  status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  created_at datetime DEFAULT NULL COMMENT '创建时间',
  updated_at datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_workflow_edge_workflow (workflow_id, status),
  KEY idx_workflow_edge_from (workflow_id, from_node_key),
  KEY idx_workflow_edge_to (workflow_id, to_node_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流任务节点连线';


-- ============================================================
-- 4. API 规则角色重构表结构（Part 1：新增字段 + 唯一索引）
-- 来源：feature-api-rule-role-refactor-mysql-ddl.sql

-- ============================================================
-- Part 1：新增字段 + 唯一索引（第 1 步执行）
-- ============================================================

ALTER TABLE sys_api
    ADD COLUMN api_role varchar(32) NULL COMMENT 'API角色：SOURCE-入站源接口，TARGET-出站目标接口' AFTER api_type,
    ADD COLUMN request_data_schema text NULL COMMENT '请求结构解析' AFTER request_format,
    ADD COLUMN response_result_schema text NULL COMMENT '响应模型解析' AFTER request_data_schema,
    ADD COLUMN response_data_schema text NULL COMMENT '响应结构解析' AFTER response_result_schema;

ALTER TABLE sys_transform_task
    ADD COLUMN source_api_id bigint NULL COMMENT '源API ID' AFTER source_app_name,
    ADD COLUMN target_api_id bigint NULL COMMENT '目标API ID' AFTER target_app_name,
    ADD COLUMN target_param_rule_schema text NULL COMMENT '目标入参规则' AFTER target_model_name;

-- 创建前必须确认以下查重 SQL 无结果：
-- select tenant_id, app_id, model_code, count(*) as cnt
-- from sys_api
-- group by tenant_id, app_id, model_code
-- having count(*) > 1;
ALTER TABLE sys_api
    ADD UNIQUE KEY uk_sys_api_tenant_app_model (tenant_id, app_id, model_code);

-- ============================================================
-- 5. 租户短信配置与模板
-- 签名/密钥是全局独立配置；模板挂在短信配置下；租户通过挂载表显式使用短信配置。
-- template_code 必须使用 SmsTemplateEnum 的枚举名（如 REGISTER）。
-- ============================================================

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
