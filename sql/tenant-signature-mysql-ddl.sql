-- 分支：master；数据库：MySQL；执行顺序：DDL → DML。
-- 每租户保留一行，删除后恢复原行；禁用和删除均拒绝发送。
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
