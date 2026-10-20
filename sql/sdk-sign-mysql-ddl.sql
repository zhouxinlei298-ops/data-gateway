-- ============================================================
-- 文件：sdk-sign-mysql-ddl.sql
-- 分支：sdk-sign | 数据库：MySQL | 类型：DDL
-- 说明：V3 请求签名增强，为当前签名配置增加密钥版本。
-- 执行顺序：1. sdk-sign-mysql-ddl.sql
-- ============================================================

ALTER TABLE sys_application_signature
    ADD COLUMN key_version INT NOT NULL DEFAULT 1 COMMENT '签名密钥版本' AFTER algorithm_name;
