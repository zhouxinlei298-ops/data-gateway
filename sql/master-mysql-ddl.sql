-- =====================================================================
-- 文件：master-mysql-ddl.sql
-- 类型：DDL（管理面唯一索引专项）
-- 分支：master
-- 任务：管理功能实施计划 2-8「唯一索引（仅四个）」（任务号 T10）
-- 计划：docs/data-gateway/plans/2026-12-18-management-implementation-plan.md
-- 方言：MySQL 5.7 / 8.x（与 gateway-full-idempotent-mysql-ddl.sql 同一兼容口径）
--
-- 用途：
--   为管理面四张表补建唯一索引并删除模型表旧唯一键，落实施计划冻结决策
--   「唯一索引只加四个；version 仅作展示字段，不参与唯一」：
--     1) sys_model               删 uk_sys_api_model_code_version(type,code,version)，
--                                加 uk_sys_model_type_code(type,code)
--     2) sys_api_request_field   加 uk_api_request_field_api_code_loc(api_id,field_code,location)
--     3) sys_api_response_field  加 uk_api_response_field_api_code(api_id,field_code)
--     4) sys_workflow_definition 加 uk_workflow_key_version(workflow_key,version)
--
-- 幂等机制（沿用 gateway-full-idempotent-mysql-ddl.sql 既有惯例）：
--   MySQL 5.7/8.x 均无 DROP/ADD INDEX 的 IF NOT EXISTS 语法，先查
--   information_schema.statistics 判断索引是否已存在，仅对缺失项通过
--   PREPARE/EXECUTE 执行动态 ALTER；重复执行自动跳过并打印 [skip] 日志。
--
-- 执行前提（必须）：
--   1. 先在目标库执行 master-mysql-dml.sql「A 查重预检」段，确认四张表均无
--      存量重复（预期 0 行）；存在重复先按该文件「B 去重草案」处理（保留规则
--      需业务确认）并重跑预检归零后，再执行本文件。
--   2. 本文件不加列、不改数据；任一步骤失败时修正数据后可整文件重跑（幂等）。
--
-- 决策：sys_application 不加 (tenant_id, app_type) 唯一索引
--   sys_application 含 @TableLogic 逻辑删除列 is_delete（实体 Application.isDelete，
--   0-未删除 / 1-已删除，已删除行物理保留）；若对 (tenant_id, app_type) 建唯一
--   索引，is_delete=1 的历史行将永久占用唯一键，破坏「删除后重建同编码应用」
--   语义。app_type 防重改由应用层保障：租户锁 tenant:{tid}:application
--   （ManagementLockKeys 锁矩阵）+ 保存/导入前 count 校验（实施计划冻结决策
--   第 22 行「app_type 不加唯一索引（逻辑删除行会永久占位，改用租户锁+count）」）。
--
-- 逻辑删除与唯一索引的冲突检查结论（逐表核对实体 @TableLogic 与表结构）：
--   - sys_api_request_field / sys_api_response_field / sys_workflow_definition：
--     表无逻辑删除列、实体无 @TableLogic，不存在已删除行占用唯一键问题；
--   - sys_model：表无逻辑删除列、实体无 @TableLogic，但业务以 status=3 标记
--     「已删除」（1-启用，2-停用，3-已删除），该行保留且仍占用 (type, code)
--     唯一键：同 (type, code) 重建模型需先物理清理已删除行（或复用旧行），
--     由模型全局锁内的业务校验保障（实施计划冻结决策口径，评审已接受）；
--   - 仓库无 deleted_at / deleted_set 类既有惯例结构，无需额外列改造。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. sys_model：删旧唯一键（type,code,version），改唯一键 (type,code)
--    模型为全局模型（无 tenant_id，实施计划冻结决策）；version 降级为展示
--    字段。先删旧键、后加新键；若加新键因意外重复失败，旧键已不在——修正
--    数据（见 dml 文件 B 段）后重跑本文件即可（1.1 会自动跳过）。
-- ---------------------------------------------------------------------

-- 1.1 删除旧索引 uk_sys_api_model_code_version（存在才删）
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