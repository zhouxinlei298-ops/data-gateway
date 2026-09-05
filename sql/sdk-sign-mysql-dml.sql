-- V3 密钥轮换初始迁移：把现有 HMAC-SHA256 签名配置复制为多版本密钥表的首个版本。
-- 执行顺序：sdk-sign-mysql-ddl.sql -> 本脚本；本脚本只做一次性初始化，重复执行不会改写已有密钥。
INSERT IGNORE INTO sys_application_signature_key (
    id,
    tenant_id,
    app_id,
    key_version,
    algorithm,
    secret_key,
    key_type,
    status,
    activated_at,
    created_at,
    created_by,
    updated_at,
    updated_by
)
SELECT app_sign.id,
       app_sign.tenant_id,
       app_sign.app_id,
       COALESCE(app_sign.key_version, 1),
       app_sign.sign_algorithm,
       TRIM(app_sign.app_secret),
       'SYMMETRIC',
       'ACTIVE',
       COALESCE(app_sign.created_at, CURRENT_TIMESTAMP(3)),
       COALESCE(app_sign.created_at, CURRENT_TIMESTAMP(3)),
       app_sign.created_by,
       COALESCE(app_sign.updated_at, CURRENT_TIMESTAMP(3)),
       app_sign.updated_by
FROM sys_application_signature app_sign
WHERE app_sign.sign_algorithm = 'HMAC-SHA256'
  AND app_sign.app_secret IS NOT NULL
  AND OCTET_LENGTH(TRIM(app_sign.app_secret)) >= 32;
