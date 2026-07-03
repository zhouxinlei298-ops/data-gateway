-- ============================================================
-- 文件：feat-model-scope-mysql-dml.sql
-- 数据库：MySQL  |  类型：DML
-- 说明：从 sys_api、sys_api_request_field、sys_api_response_field 回填模型/模型字段租户范围
-- 执行前提：已完成 feat-model-scope-mysql-ddl.sql
-- ============================================================

-- 1. 回填模型租户范围：租户只要配置过某 model_code 的 API，即认为使用该模型。
INSERT INTO sys_model_scope (
    id, model_id, tenant_id, tenant_name, created_by, created_at, updated_by, updated_at
)
SELECT
    UUID_SHORT(),
    src.model_id,
    src.tenant_id,
    src.tenant_name,
    'migration',
    NOW(),
    'migration',
    NOW()
FROM (
    SELECT DISTINCT
        m.id AS model_id,
        a.tenant_id,
        COALESCE(t.name, a.tenant_id) AS tenant_name
    FROM sys_api a
    JOIN sys_model m
      ON m.code = a.model_code
     AND (m.type = a.app_type OR a.app_type IS NULL OR a.app_type = '')
    LEFT JOIN tenant_info t ON t.tenant_id = a.tenant_id
    WHERE a.tenant_id IS NOT NULL
      AND a.tenant_id <> ''
      AND a.model_code IS NOT NULL
      AND a.model_code <> ''
) src
ON DUPLICATE KEY UPDATE
    tenant_name = VALUES(tenant_name),
    updated_by = VALUES(updated_by),
    updated_at = VALUES(updated_at);


-- 2. 回填模型字段租户范围：请求字段与响应字段都纳入统计。
INSERT INTO sys_model_data_scope (
    id, model_data_id, model_id, tenant_id, tenant_name, created_by, created_at, updated_by, updated_at
)
SELECT
    UUID_SHORT(),
    src.model_data_id,
    src.model_id,
    src.tenant_id,
    src.tenant_name,
    'migration',
    NOW(),
    'migration',
    NOW()
FROM (
    SELECT DISTINCT
        md.id AS model_data_id,
        md.model_id,
        a.tenant_id,
        COALESCE(t.name, a.tenant_id) AS tenant_name
    FROM sys_api_request_field rf
    JOIN sys_api a ON a.id = rf.api_id
    JOIN sys_model_data md ON md.id = rf.model_data_id
    JOIN sys_model m
      ON m.id = md.model_id
     AND m.code = a.model_code
     AND (m.type = a.app_type OR a.app_type IS NULL OR a.app_type = '')
    LEFT JOIN tenant_info t ON t.tenant_id = a.tenant_id
    WHERE rf.model_data_id IS NOT NULL
      AND a.tenant_id IS NOT NULL
      AND a.tenant_id <> ''

    UNION

    SELECT DISTINCT
        md.id AS model_data_id,
        md.model_id,
        a.tenant_id,
        COALESCE(t.name, a.tenant_id) AS tenant_name
    FROM sys_api_response_field rf
    JOIN sys_api a ON a.id = rf.api_id
    JOIN sys_model_data md ON md.id = rf.model_data_id
    JOIN sys_model m
      ON m.id = md.model_id
     AND m.code = a.model_code
     AND (m.type = a.app_type OR a.app_type IS NULL OR a.app_type = '')
    LEFT JOIN tenant_info t ON t.tenant_id = a.tenant_id
    WHERE rf.model_data_id IS NOT NULL
      AND a.tenant_id IS NOT NULL
      AND a.tenant_id <> ''
) src
ON DUPLICATE KEY UPDATE
    model_id = VALUES(model_id),
    tenant_name = VALUES(tenant_name),
    updated_by = VALUES(updated_by),
    updated_at = VALUES(updated_at);
