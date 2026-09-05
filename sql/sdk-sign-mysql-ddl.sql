-- V3 请求签名第一版：为当前签名配置增加密钥版本。
ALTER TABLE sys_application_signature
    ADD COLUMN key_version INT NOT NULL DEFAULT 1 COMMENT '签名密钥版本' AFTER algorithm_name;

-- V3 密钥轮换：保存应用的多版本签名密钥。执行本脚本并确认表结构落库后，
-- 再使用 code-generator 生成对应实体、Mapper、仓储与服务代码。
CREATE TABLE sys_application_signature_key (
    id BIGINT UNSIGNED NOT NULL COMMENT '主键ID',
    tenant_id VARCHAR(64) NOT NULL COMMENT '租户ID',
    app_id VARCHAR(64) NOT NULL COMMENT '应用ID',
    key_version INT NOT NULL COMMENT '签名密钥版本',
    algorithm VARCHAR(64) NOT NULL COMMENT '签名算法',
    secret_key VARCHAR(512) NOT NULL COMMENT '对称签名密钥',
    public_key VARCHAR(1024) NULL COMMENT '非对称签名公钥，当前版本可为空',
    key_type VARCHAR(32) NOT NULL DEFAULT 'SYMMETRIC' COMMENT '密钥类型：SYMMETRIC/ASYMMETRIC',
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT '密钥状态：ACTIVE/ROTATING/REVOKED',
    activated_at DATETIME(3) NULL COMMENT '生效时间',
    expired_at DATETIME(3) NULL COMMENT '失效时间',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    created_by VARCHAR(64) NULL COMMENT '创建人',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    updated_by VARCHAR(64) NULL COMMENT '更新人',
    PRIMARY KEY (id),
    UNIQUE KEY uk_application_signature_key (tenant_id, app_id, key_version),
    KEY idx_application_signature_key_lookup (tenant_id, app_id, status, key_version)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '应用签名密钥';
