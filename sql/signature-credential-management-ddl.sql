-- ============================================================
-- 文件：signature-credential-management-ddl.sql
-- 类型：DDL
-- 说明：签名凭据签发管理面的版本状态与加密材料字段。
-- 执行顺序：sdk-sign-mysql-ddl.sql 之后执行。
-- 注意：MySQL 单条 ALTER 内相互 AFTER 引用同语句新增列会报
--       Unknown column，拆分为逐列独立执行（MySQL 8.4 实测验证）。
-- ============================================================

ALTER TABLE sys_application_signature
    ADD COLUMN credential_state VARCHAR(16) NOT NULL DEFAULT 'ACTIVE'
        COMMENT '凭据状态：ACTIVE/RETIRING/REVOKED/EXPIRED' AFTER key_version;

ALTER TABLE sys_application_signature
    ADD COLUMN enabled TINYINT(1) NOT NULL DEFAULT 1
        COMMENT '是否允许验签' AFTER credential_state;

ALTER TABLE sys_application_signature
    ADD COLUMN valid_from DATETIME(6) NOT NULL DEFAULT '1970-01-01 00:00:00'
        COMMENT '生效时间（UTC）' AFTER enabled;

ALTER TABLE sys_application_signature
    ADD COLUMN valid_until DATETIME(6) NOT NULL DEFAULT '9999-12-31 23:59:59'
        COMMENT '过期时间（UTC）' AFTER valid_from;
