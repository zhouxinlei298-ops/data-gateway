-- ============================================================
-- 文件：feat-basic-mapping-mysql-ddl.sql
-- 分支：feat-basic-mapping  |  数据库：MySQL  |  类型：DDL
-- 说明：字段映射取值模式 + 映射规则/模板功能的表结构变更（建表 / 加列 / 删列）
-- 来源：合并自 2026-06-10-field-mapping-mode.sql、2026-06-11-mapping-rule.sql、2026-06-12-mapping-rule-template.sql
-- 命名规则：{分支名}-{数据库类型}-{ddl|dml}.sql
-- ============================================================
--
-- ⚠️ 执行顺序（与 dml 文件配合，务必遵守）：
--   1. 执行本文件「Part 1」（建表 + 加列）
--   2. 执行 feat-basic-mapping-mysql-dml.sql（数据初始化与兼容迁移）
--   3. 执行本文件「Part 2」（删除旧列 sys_api_request_field.value_mapping_id）
--      —— Part 2 必须在 dml 兼容迁移之后执行：迁移所依赖的源列在 Part 2 才被删除，
--         若提前执行，dml 中的 UPDATE ... JOIN sys_api_request_field 将因列不存在而失败。
-- ============================================================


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
-- Part 2：删列（第 3 步执行，必须在 dml 文件之后）
-- ============================================================

-- 来源：2026-06-10-field-mapping-mode.sql
-- sys_api_request_field.value_mapping_id 的数据已由 dml 文件迁移至 sys_field_mapping.value_mapping_id，
-- 故在数据迁移完成后，从 API 字段定义表移除该列。
ALTER TABLE sys_api_request_field
    DROP COLUMN value_mapping_id;
