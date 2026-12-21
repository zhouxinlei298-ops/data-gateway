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