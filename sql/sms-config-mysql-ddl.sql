-- ============================================================
-- 文件：sms-config-mysql-ddl.sql
-- 分支：sms-config | 数据库：MySQL | 类型：DDL
-- 说明：租户短信配置、模板与挂载关系。
-- 执行顺序：1. sms-config-mysql-ddl.sql
-- 补充说明：短信配置与模板是全局表；租户关系只由挂载表表达。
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
