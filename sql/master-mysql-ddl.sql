SET @old_idx_exists := (
    SELECT COUNT(*)
      FROM information_schema.statistics
     WHERE table_schema = DATABASE()
       AND table_name = 'sys_model'
       AND index_name = 'uk_sys_api_model_code_version'
);
SET @ddl := IF(@old_idx_exists > 0,
    'ALTER TABLE sys_model DROP INDEX uk_sys_api_model_code_version',
    'SELECT ''[skip] sys_model.uk_sys_api_model_code_version 不存在（已删或未建过）'' AS idempotent_log');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 1.2 补建唯一索引 (type, code)（不存在才建）
SET @idx_exists := (
    SELECT COUNT(*)
      FROM information_schema.statistics
     WHERE table_schema = DATABASE()
       AND table_name = 'sys_model'
       AND index_name = 'uk_sys_model_type_code'
);
SET @ddl := IF(@idx_exists = 0,
    'ALTER TABLE sys_model ADD UNIQUE KEY uk_sys_model_type_code (type, code)',
    'SELECT ''[skip] sys_model.uk_sys_model_type_code 已存在'' AS idempotent_log');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------
-- 2. sys_api_request_field：(api_id, field_code, location) 唯一
--    表无逻辑删除列（实体 ApiRequestField 无 @TableLogic），无占位冲突。
--    索引长度：8 + 256*4 + 1 = 1033 字节 < InnoDB 3072 字节上限，5.7/8.x 均可。
-- ---------------------------------------------------------------------
SET @idx_exists := (
    SELECT COUNT(*)
      FROM information_schema.statistics
     WHERE table_schema = DATABASE()
       AND table_name = 'sys_api_request_field'
       AND index_name = 'uk_api_request_field_api_code_loc'
);
SET @ddl := IF(@idx_exists = 0,
    'ALTER TABLE sys_api_request_field ADD UNIQUE KEY uk_api_request_field_api_code_loc (api_id, field_code, location)',
    'SELECT ''[skip] sys_api_request_field.uk_api_request_field_api_code_loc 已存在'' AS idempotent_log');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------
-- 3. sys_api_response_field：(api_id, field_code) 唯一
--    表无逻辑删除列（实体 ApiResponseField 无 @TableLogic），无占位冲突。
-- ---------------------------------------------------------------------
SET @idx_exists := (
    SELECT COUNT(*)
      FROM information_schema.statistics
     WHERE table_schema = DATABASE()
       AND table_name = 'sys_api_response_field'
       AND index_name = 'uk_api_response_field_api_code'
);
SET @ddl := IF(@idx_exists = 0,
    'ALTER TABLE sys_api_response_field ADD UNIQUE KEY uk_api_response_field_api_code (api_id, field_code)',
    'SELECT ''[skip] sys_api_response_field.uk_api_response_field_api_code 已存在'' AS idempotent_log');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------
-- 4. sys_workflow_definition：(workflow_key, version) 唯一
--    幂等基线（gateway-full-idempotent-mysql-ddl.sql 1.5 节）新建库已内置
--    同名唯一键，此处检测后自动跳过；存量库（如 loadtest/env/mysql/init/
--    01-schema.sql 口径）仅有普通索引 idx_workflow_definition_key(workflow_key,
--    version)，需补建唯一键。该普通索引与唯一键同列共存属冗余但无害，本次
--    不删除，是否清理由 DBA 自行决定。工作流为全局资源（无 tenant_id）。
-- ---------------------------------------------------------------------
SET @idx_exists := (
    SELECT COUNT(*)
      FROM information_schema.statistics
     WHERE table_schema = DATABASE()
       AND table_name = 'sys_workflow_definition'
       AND index_name = 'uk_workflow_key_version'
);
SET @ddl := IF(@idx_exists = 0,
    'ALTER TABLE sys_workflow_definition ADD UNIQUE KEY uk_workflow_key_version (workflow_key, version)',
    'SELECT ''[skip] sys_workflow_definition.uk_workflow_key_version 已存在'' AS idempotent_log');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------
-- 5. sys_application：不加 (tenant_id, app_type) 唯一索引（决策见文件头）
--    本段为纯注释决策留档，无任何操作。防重由租户锁+count 在应用层保障。
-- ---------------------------------------------------------------------

-- ---------------------------------------------------------------------
-- 6. 执行后核对（只读）：确认四个唯一索引均已就位
--    预期返回 4 行，uniqueness 均为 UNIQUE
-- ---------------------------------------------------------------------
SELECT table_name,
       index_name,
       GROUP_CONCAT(column_name ORDER BY seq_in_index) AS key_columns,
       IF(non_unique = 0, 'UNIQUE', 'NOT-UNIQUE') AS uniqueness
  FROM information_schema.statistics
 WHERE table_schema = DATABASE()
   AND index_name IN ('uk_sys_model_type_code',
                      'uk_api_request_field_api_code_loc',
                      'uk_api_response_field_api_code',
                      'uk_workflow_key_version')
 GROUP BY table_name, index_name, non_unique
 ORDER BY table_name;