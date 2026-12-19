-- =====================================================================
-- 文件：master-mysql-dml.sql
-- 类型：DML（管理面唯一索引配套：查重预检 + 去重草案）
-- 分支：master
-- 任务：管理功能实施计划 2-8「唯一索引（仅四个）」（任务号 T10）
-- 计划：docs/data-gateway/plans/2026-12-18-management-implementation-plan.md
-- 方言：MySQL 5.7 / 8.x
--
-- 用途：配套 master-mysql-ddl.sql 的执行前置与应急工具，分两段：
--   A 查重预检：只读 SELECT，各环境执行 DDL 前必跑，直接执行无副作用；
--   B 去重草案：仅当 A 段查出存量重复时使用，整段为注释，保留规则需
--     业务确认后由用户取消注释执行（本脚本绝不自动改数据）。
--
-- 预期结果（据 2026-12-18 管理功能审计底稿：模型/字段/workflow 本地库
-- 当前均为 0 冲突；本脚本供各环境执行前先行确认）：
--   A 段全部查询预期返回空集（0 行）；任一查询有返回行即代表存在存量
--   重复，加对应唯一索引会失败，须先走 B 段去重。
--
-- 逻辑删除口径说明（逐表按实体 @TableLogic 注解与表结构核对）：
--   - sys_application：实体 Application.isDelete 带 @TableLogic，列 is_delete
--     （0-未删除 / 1-已删除，行物理保留）→ 活跃视角过滤 is_delete = 0；
--   - sys_model：实体 Model 无 @TableLogic，表无逻辑删除列，业务以 status=3
--     标记「已删除」（1-启用，2-停用，3-已删除）→ 活跃视角过滤 status <> 3；
--   - sys_api_request_field / sys_api_response_field / sys_workflow_definition：
--     实体无 @TableLogic、表无逻辑删除列 → 仅有全量视角（其 status 列为
--     启用/禁用开关，语义上不是删除标记，不做过滤）。
--   每组预检给出两个视角：「冲突视角」（全量行，唯一索引不过滤删除标记，
--   该口径必须为 0 行才能加索引）与「活跃视角」（仅未删除/未标记删除行，
--   供业务判断重复是否由已删除行造成，并辅助 B 段去重取舍）。
-- =====================================================================


-- #####################################################################
-- #  A 查重预检（只读，可直接整段执行）                                #
-- #####################################################################

-- ---------------------------------------------------------------------
-- A1. sys_application：(tenant_id, app_type) 重复排查
--     说明：本表按实施计划决策【不加】唯一索引（逻辑删除行永久占位问题，
--     防重由租户锁+count 保障，见 master-mysql-ddl.sql 文件头决策注释），
--     以下查询仅供业务排查应用重名现状，不作为加索引前置条件。
-- ---------------------------------------------------------------------
-- A1-1 冲突视角：全量行（含 is_delete=1）
SELECT tenant_id, app_type, COUNT(*) AS dup_cnt,
       GROUP_CONCAT(id ORDER BY id) AS dup_ids
  FROM sys_application
 GROUP BY tenant_id, app_type
HAVING COUNT(*) > 1;

-- A1-2 活跃视角：仅未删除行
SELECT tenant_id, app_type, COUNT(*) AS dup_cnt,
       GROUP_CONCAT(id ORDER BY id) AS dup_ids
  FROM sys_application
 WHERE is_delete = 0
 GROUP BY tenant_id, app_type
HAVING COUNT(*) > 1;

-- ---------------------------------------------------------------------
-- A2. sys_model：(type, code) 重复 —— 唯一索引 uk_sys_model_type_code
--     将建在本组合上，A2-1 冲突视角必须为 0 行。模型为全局模型（无
--     tenant_id）；status=3 已删除行同样占用唯一键，必须计入冲突视角。
-- ---------------------------------------------------------------------
-- A2-1 冲突视角：全量行（含 status=3 已删除行）
SELECT type, code, COUNT(*) AS dup_cnt,
       GROUP_CONCAT(id ORDER BY id) AS dup_ids
  FROM sys_model
 GROUP BY type, code
HAVING COUNT(*) > 1;

-- A2-2 活跃视角：仅未删除行（status <> 3）
SELECT type, code, COUNT(*) AS dup_cnt,
       GROUP_CONCAT(id ORDER BY id) AS dup_ids
  FROM sys_model
 WHERE status <> 3
 GROUP BY type, code
HAVING COUNT(*) > 1;

-- ---------------------------------------------------------------------
-- A3. sys_api_request_field：(api_id, field_code, location) 重复 ——
--     唯一索引 uk_api_request_field_api_code_loc 前置检查，必须为 0 行。
--     表无逻辑删除列，仅全量视角。
-- ---------------------------------------------------------------------
SELECT api_id, field_code, location, COUNT(*) AS dup_cnt,
       GROUP_CONCAT(id ORDER BY id) AS dup_ids
  FROM sys_api_request_field
 GROUP BY api_id, field_code, location
HAVING COUNT(*) > 1;

-- ---------------------------------------------------------------------
-- A4. sys_api_response_field：(api_id, field_code) 重复 ——
--     唯一索引 uk_api_response_field_api_code 前置检查，必须为 0 行。
--     表无逻辑删除列，仅全量视角。
-- ---------------------------------------------------------------------
SELECT api_id, field_code, COUNT(*) AS dup_cnt,
       GROUP_CONCAT(id ORDER BY id) AS dup_ids
  FROM sys_api_response_field
 GROUP BY api_id, field_code
HAVING COUNT(*) > 1;

-- ---------------------------------------------------------------------
-- A5. sys_workflow_definition：(workflow_key, version) 重复 ——
--     唯一索引 uk_workflow_key_version 前置检查，必须为 0 行。
--     表无逻辑删除列；工作流为全局资源（无 tenant_id），仅全量视角。
-- ---------------------------------------------------------------------
SELECT workflow_key, version, COUNT(*) AS dup_cnt,
       GROUP_CONCAT(id ORDER BY id) AS dup_ids
  FROM sys_workflow_definition
 GROUP BY workflow_key, version
HAVING COUNT(*) > 1;


-- #####################################################################
-- #  B 去重 DML 草案（整段为注释，默认不执行）                        #
-- #                                                                   #
-- #  ★ 保留规则需业务确认后执行 ★                                    #
-- #                                                                   #
-- #  使用方法：                                                        #
-- #  1. 仅当 A 段对应查询非空时，处理对应表的 B 段；                    #
-- #  2. 默认保留规则：每组保留 id 最小（最早创建）的一行，其余删除；     #
-- #    「保留哪条」可能存在业务语义差异（如保留最新、保留启用行等），    #
-- #    必须由业务确认后再执行，必要时自行调整 ORDER BY；                #
-- #  3. 先跑 B?-1 预览（只读）核对将删除的行清单，业务确认后取消        #
-- #    B?-2 删除语句的注释执行；                                       #
-- #  4. 删除后重跑 A 段确认归零，再执行 master-mysql-ddl.sql；          #
-- #  5. sys_application 不提供去重段：本表不加唯一索引，防重由租户锁    #
-- #    +count 在应用层保障，重名历史数据无需去重。                      #
-- #####################################################################

-- ---------------------------------------------------------------------
-- B2. sys_model 去重草案（组键 type, code；保留规则需业务确认后执行）
-- ---------------------------------------------------------------------
-- B2-1 预览将删除的行（只读）
-- SELECT DISTINCT f.id, f.type, f.code, f.status, f.version, f.created_at,
--        '将被删除（保留同组最小 id）' AS remark
--   FROM sys_model f
--   JOIN sys_model k
--     ON f.type = k.type AND f.code = k.code
--    AND f.id > k.id
--  ORDER BY f.type, f.code, f.id;

-- B2-2 执行删除（保留每组最小 id）
-- DELETE f
--   FROM sys_model f
--   JOIN sys_model k
--     ON f.type = k.type AND f.code = k.code
--    AND f.id > k.id;

-- ---------------------------------------------------------------------
-- B3. sys_api_request_field 去重草案（组键 api_id, field_code, location；
--     保留规则需业务确认后执行）
-- ---------------------------------------------------------------------
-- B3-1 预览将删除的行（只读）
-- SELECT DISTINCT f.id, f.tenant_id, f.api_id, f.field_code, f.location,
--        f.version, f.created_at,
--        '将被删除（保留同组最小 id）' AS remark
--   FROM sys_api_request_field f
--   JOIN sys_api_request_field k
--     ON f.api_id = k.api_id AND f.field_code = k.field_code
--    AND f.location = k.location
--    AND f.id > k.id
--  ORDER BY f.api_id, f.field_code, f.location, f.id;

-- B3-2 执行删除（保留每组最小 id）
-- DELETE f
--   FROM sys_api_request_field f
--   JOIN sys_api_request_field k
--     ON f.api_id = k.api_id AND f.field_code = k.field_code
--    AND f.location = k.location
--    AND f.id > k.id;

-- ---------------------------------------------------------------------
-- B4. sys_api_response_field 去重草案（组键 api_id, field_code；
--     保留规则需业务确认后执行）
-- ---------------------------------------------------------------------
-- B4-1 预览将删除的行（只读）
-- SELECT DISTINCT f.id, f.tenant_id, f.api_id, f.field_code, f.version,
--        f.created_at,
--        '将被删除（保留同组最小 id）' AS remark
--   FROM sys_api_response_field f
--   JOIN sys_api_response_field k
--     ON f.api_id = k.api_id AND f.field_code = k.field_code
--    AND f.id > k.id
--  ORDER BY f.api_id, f.field_code, f.id;

-- B4-2 执行删除（保留每组最小 id）
-- DELETE f
--   FROM sys_api_response_field f
--   JOIN sys_api_response_field k
--     ON f.api_id = k.api_id AND f.field_code = k.field_code
--    AND f.id > k.id;

-- ---------------------------------------------------------------------
-- B5. sys_workflow_definition 去重草案（组键 workflow_key, version；
--     保留规则需业务确认后执行）
--     提示：工作流有子表（sys_workflow_task_node / sys_workflow_edge /
--     sys_workflow_trigger 以 workflow_id 外挂），删除重复行前需先确认
--     保留行与被删行的子表归属，必要时把被删行的子表记录迁移到保留行，
--     或随工作流删除级联清理（参考 2-4 ME-2 删除级联语义）。
-- ---------------------------------------------------------------------
-- B5-1 预览将删除的行（只读）
-- SELECT DISTINCT f.id, f.workflow_key, f.version, f.workflow_name,
--        f.status, f.created_at,
--        '将被删除（保留同组最小 id）' AS remark
--   FROM sys_workflow_definition f
--   JOIN sys_workflow_definition k
--     ON f.workflow_key = k.workflow_key AND f.version = k.version
--    AND f.id > k.id
--  ORDER BY f.workflow_key, f.version, f.id;

-- B5-2 执行删除（保留每组最小 id；执行前先处理子表归属，见上段提示）
-- DELETE f
--   FROM sys_workflow_definition f
--   JOIN sys_workflow_definition k
--     ON f.workflow_key = k.workflow_key AND f.version = k.version
--    AND f.id > k.id;