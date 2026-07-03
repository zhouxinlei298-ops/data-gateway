-- ============================================================
-- 文件：feat-model-scope-mysql-ddl.sql
-- 数据库：MySQL  |  类型：DDL
-- 说明：模型表改名，并新增模型/模型字段租户范围表
-- 命名规则：{分支名}-{数据库类型}-{ddl|dml}.sql
-- ============================================================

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
