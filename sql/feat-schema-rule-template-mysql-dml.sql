-- 结构规则模板迁移：补齐环境变量、初始化 15 条内置模板、回填来源列、停用旧字典。
-- 执行顺序：本脚本一次执行完成；前置 DDL 已建表并追加四个来源列。幂等，可重复执行。

-- ========== 0. 迁移前核对（期望依次为 0、0、104，且最后一项只有一组） ==========
SELECT COUNT(*) AS cnt FROM sys_api WHERE api_role = 'SOURCE' AND (request_data_schema IS NULL OR request_data_schema = '');
SELECT COUNT(*) AS cnt FROM sys_api WHERE api_role = 'TARGET' AND (response_result_schema IS NULL OR response_result_schema = '');
SELECT COUNT(*) AS cnt FROM sys_api a WHERE a.api_role = 'TARGET' AND a.response_result_schema IS NOT NULL AND a.response_result_schema <> '' AND CAST(a.response_result_schema AS JSON) NOT IN (SELECT CAST(data_value AS JSON) FROM sys_dict WHERE data_type = 'responseResultSchema' AND data_value IS NOT NULL);
SELECT COUNT(*) AS cnt, a.response_result_schema FROM sys_api a WHERE a.api_role = 'TARGET' AND a.response_result_schema IS NOT NULL AND a.response_result_schema <> '' AND CAST(a.response_result_schema AS JSON) NOT IN (SELECT CAST(data_value AS JSON) FROM sys_dict WHERE data_type = 'responseResultSchema' AND data_value IS NOT NULL) GROUP BY a.response_result_schema;

-- ========== 1. 补齐一体化目标入参规则引用的环境变量（迁移前必须先补） ==========
-- AP20251120114（租户 330324）platNo 取 XEUP100000014，AP20260326145（租户 331002）取 XEUP100000015，均按现有最大编号自增。
-- cstNo、signType、version 沿用现有 9 个一体化应用共用的固定值。
SET @env_seq = 4000000000000000100;
INSERT INTO sys_environment_variable (id, tenant_id, app_id, app_type, app_name, variable_key, variable_name, variable_value, variable_type, required, description, version, status, created_by, created_at)
SELECT @env_seq := @env_seq + 1, a.tenant_id, a.app_id, a.app_type, a.app_name, e.variable_key, e.variable_name, e.variable_value, 1, 1, e.description, '1.0', 1, 'system', NOW()
  FROM sys_application a
  JOIN (
    SELECT 'cstNo' AS variable_key, '客户编号' AS variable_name, 'XEJGPT' AS variable_value, '验签' AS description
    UNION ALL SELECT 'platNo', '平台编号', 'XEUP100000014', '平台唯一编号'
    UNION ALL SELECT 'version', '版本号', '1.0', '版本号'
    UNION ALL SELECT 'signType', '签名类型', 'SM4', '签名类型'
  ) e
 WHERE a.app_id = 'AP20251120114'
   AND NOT EXISTS (SELECT 1 FROM sys_environment_variable v WHERE v.app_id = a.app_id AND v.variable_key = e.variable_key);
SET @env_seq = 4000000000000000200;
INSERT INTO sys_environment_variable (id, tenant_id, app_id, app_type, app_name, variable_key, variable_name, variable_value, variable_type, required, description, version, status, created_by, created_at)
SELECT @env_seq := @env_seq + 1, a.tenant_id, a.app_id, a.app_type, a.app_name, e.variable_key, e.variable_name, e.variable_value, 1, 1, e.description, '1.0', 1, 'system', NOW()
  FROM sys_application a
  JOIN (
    SELECT 'cstNo' AS variable_key, '客户编号' AS variable_name, 'XEJGPT' AS variable_value, '验签' AS description
    UNION ALL SELECT 'platNo', '平台编号', 'XEUP100000015', '平台唯一编号'
    UNION ALL SELECT 'version', '版本号', '1.0', '版本号'
    UNION ALL SELECT 'signType', '签名类型', 'SM4', '签名类型'
  ) e
 WHERE a.app_id = 'AP20260326145'
   AND NOT EXISTS (SELECT 1 FROM sys_environment_variable v WHERE v.app_id = a.app_id AND v.variable_key = e.variable_key);

-- ========== 2. 初始化 15 条内置模板（按 template_code upsert，不覆盖创建信息） ==========
SET @tpl_seq = 4000000000000000000;
INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'REQUEST_DATA.WRAP_KEY.DATA_INFO', '请求 dataInfo 结构', 'REQUEST_DATA', 'WRAP_KEY', NULL, NULL, NULL, '{"dataKey":"dataInfo","dataType":"JSON","required":true}', '{"type":"OBJECT","required":false,"description":"请求dataInfo结构","properties":{"dataInfo":{"type":"JSON","required":true,"description":"dataInfo","x-role":"request_data"}}}', '075f942ebce051627e618e65e086e9b36e9710eaa9cf3c29d42153d2dbacd7b1', 1, 1, 10, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'REQUEST_DATA.WRAP_KEY.DATA_LIST', '请求 dataList 结构', 'REQUEST_DATA', 'WRAP_KEY', NULL, NULL, NULL, '{"dataKey":"dataList","dataType":"JSON_ARRAY","required":true}', '{"type":"OBJECT","required":false,"description":"请求dataList结构","properties":{"dataList":{"type":"JSON_ARRAY","required":true,"description":"dataList","x-role":"request_data"}}}', '527ffe6ffe7bd4f62bd4977da3985ddebd96ad2be293fc849fe5ef85a814b893', 1, 1, 20, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'REQUEST_DATA.WHOLE.JSON', '请求 JSON 结构', 'REQUEST_DATA', 'WHOLE', NULL, NULL, NULL, '{"dataType":"JSON"}', '{"type":"JSON","required":false,"description":"JSON对象请求结构","x-role":"request_data"}', 'db0cb33192cf0232521eb7f82b67de9f9bacad866421c77d87c52eb0cfa68495', 1, 1, 30, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'REQUEST_DATA.WHOLE.JSON_ARRAY', '请求 JSON 集合结构', 'REQUEST_DATA', 'WHOLE', NULL, NULL, NULL, '{"dataType":"JSON_ARRAY"}', '{"type":"JSON_ARRAY","required":false,"description":"JSON对象集合结构","x-role":"request_data"}', 'bca99409b7ba78db420012f055c684593e1a6197fc784ebc900f6bf24eb0f874', 1, 1, 40, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'RESPONSE_RESULT.STATUS_CODE.GENERAL', '通用响应信息模型（提示消息可选）', 'RESPONSE_RESULT', 'STATUS_CODE', NULL, 'TARGET', NULL, '{"statusCodeField":"code","statusCodeType":"NUMBER","statusMessageField":"message","statusMessageRequired":false,"resultDataFields":["result"],"errorCodeField":"errorCode","errorMessageFields":["errorMessage"]}', '{"type":"OBJECT","required":true,"description":"响应信息模型","properties":{"code":{"type":"NUMBER","required":true,"description":"响应状态码","x-role":"status_code"},"message":{"type":"STRING","required":false,"description":"响应消息","x-role":"status_message"},"result":{"type":"OBJECT","required":false,"description":"返回值","x-role":"result_data"},"errorCode":{"type":"STRING","required":false,"description":"错误异常码","x-role":"error_code"},"errorMessage":{"type":"STRING","required":false,"description":"错误信息","x-role":"error_message"}}}', '0f625d9771cef90d285032f953b2069670e1c9fcca76f7198fb3bd6b66af0b5a', 1, 1, 50, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'RESPONSE_RESULT.STATUS_CODE.GENERAL_REQUIRED_MESSAGE', '通用响应信息模型（提示消息必填）', 'RESPONSE_RESULT', 'STATUS_CODE', NULL, 'TARGET', NULL, '{"statusCodeField":"code","statusCodeType":"NUMBER","statusMessageField":"message","statusMessageRequired":true,"resultDataFields":["result"],"errorCodeField":"errorCode","errorMessageFields":["errorMessage"]}', '{"type":"OBJECT","required":true,"description":"响应信息模型","properties":{"code":{"type":"NUMBER","required":true,"description":"响应状态码","x-role":"status_code"},"message":{"type":"STRING","required":true,"description":"响应消息","x-role":"status_message"},"result":{"type":"OBJECT","required":false,"description":"返回值","x-role":"result_data"},"errorCode":{"type":"STRING","required":false,"description":"错误异常码","x-role":"error_code"},"errorMessage":{"type":"STRING","required":false,"description":"错误信息","x-role":"error_message"}}}', '062edb73010026cebb17814002d3dc250d5dc4f02e902eefe8d7d330e564cb6e', 1, 1, 60, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'RESPONSE_RESULT.STATUS_CODE.PINMING', '品茗响应信息模型', 'RESPONSE_RESULT', 'STATUS_CODE', '品茗', 'TARGET', NULL, '{"statusCodeField":"code","statusCodeType":"NUMBER","statusMessageField":"message","statusMessageRequired":false,"resultDataFields":["data"],"errorCodeField":"errorCode","errorMessageFields":["errorMsg","msg"]}', '{"type":"OBJECT","required":true,"description":"响应信息模型","properties":{"code":{"type":"NUMBER","required":true,"description":"响应状态码","x-role":"status_code"},"message":{"type":"STRING","required":false,"description":"响应消息","x-role":"status_message"},"data":{"type":"OBJECT","required":false,"description":"返回值","x-role":"result_data"},"errorCode":{"type":"STRING","required":false,"description":"错误异常码","x-role":"error_code"},"errorMsg":{"type":"STRING","required":false,"description":"响应消息","x-role":"error_message"},"msg":{"type":"STRING","required":false,"description":"响应消息","x-role":"error_message"}}}', 'f4facd6b09daf810567e6a53bae453aea2e5d7ebee40a7aba5bf340896aaab4d', 1, 1, 70, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'RESPONSE_RESULT.STATUS_CODE.GTXD', '国泰新点响应信息模型', 'RESPONSE_RESULT', 'STATUS_CODE', '国泰新点', 'TARGET', NULL, '{"statusCodeField":"code","statusCodeType":"NUMBER","statusMessageField":"message","statusMessageRequired":false,"resultDataFields":["data"],"errorCodeField":"errorCode","errorMessageFields":["errorMessage"],"rootRequired":false}', '{"type":"OBJECT","required":false,"description":"响应信息模型","properties":{"code":{"type":"NUMBER","required":true,"description":"响应状态码","x-role":"status_code"},"message":{"type":"STRING","required":false,"description":"响应消息","x-role":"status_message"},"data":{"type":"OBJECT","required":false,"description":"返回值","x-role":"result_data"},"errorCode":{"type":"STRING","required":false,"description":"错误异常码","x-role":"error_code"},"errorMessage":{"type":"STRING","required":false,"description":"错误信息","x-role":"error_message"}}}', '608529917fb256171383fcf4ee2172fddc527a18c93a39515121f1ee304c102b', 1, 1, 80, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'RESPONSE_RESULT.STATUS_CODE.ZHENGCAIYUN', '政采云响应信息模型', 'RESPONSE_RESULT', 'STATUS_CODE', '政采云', 'TARGET', NULL, '{"statusCodeField":"code","statusCodeType":"NUMBER","statusMessageRequired":false,"resultDataFields":["data","result"],"errorCodeField":"errorCode","errorMessageFields":["msg","errorMessage"]}', '{"type":"OBJECT","required":true,"description":"响应信息模型","properties":{"code":{"type":"NUMBER","required":true,"description":"响应状态码","x-role":"status_code"},"data":{"type":"OBJECT","required":false,"description":"返回值","x-role":"result_data"},"result":{"type":"OBJECT","required":false,"description":"返回值","x-role":"result_data"},"errorCode":{"type":"STRING","required":false,"description":"错误异常码","x-role":"error_code"},"msg":{"type":"STRING","required":false,"description":"响应消息","x-role":"error_message"},"errorMessage":{"type":"STRING","required":false,"description":"错误信息","x-role":"error_message"}}}', '42b148043fe47e30c90b56b7be0930dd505724500c444ddb816f13f31a243184', 1, 1, 90, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'RESPONSE_RESULT.MATCH_VALUE.FINANCIAL', '金融服务平台响应信息模型', 'RESPONSE_RESULT', 'MATCH_VALUE', '金融服务平台', 'TARGET', NULL, '{"matchField":"respCode","matchType":"STRING","matchValue":"00000000","resultDataFields":["body"],"errorMessageFields":["respMsg"]}', '{"type":"OBJECT","required":true,"description":"响应信息模型","properties":{"respCode":{"type":"STRING","required":true,"description":"错误异常码","x-role":"error_code","matchValue":"00000000"},"body":{"type":"OBJECT","required":false,"description":"返回值","x-role":"result_data"},"respMsg":{"type":"STRING","required":false,"description":"错误信息","x-role":"error_message"}}}', 'aa942d26a7cf7e64bfbaee644b0b8d82211e9ab821cc724c9473ef84036065a0', 1, 1, 100, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'RESPONSE_DATA.WHOLE.JSON', '响应 JSON 结构', 'RESPONSE_DATA', 'WHOLE', NULL, 'TARGET', NULL, '{"dataType":"JSON"}', '{"type":"JSON","required":false,"description":"JSON对象响应结构","x-role":"response_data"}', '8f5554d43ebcb1aad098893d4983a8cb932ec14c8cd009de14f925b516254da0', 1, 1, 110, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'RESPONSE_DATA.WHOLE.JSON_ARRAY', '响应 JSON 集合结构', 'RESPONSE_DATA', 'WHOLE', NULL, 'TARGET', NULL, '{"dataType":"JSON_ARRAY"}', '{"type":"JSON_ARRAY","required":false,"description":"JSON对象集合响应结构","x-role":"response_data"}', 'a0633e938b13ce46f56c73c4524cc415e978183404c21942a258f22c7653e851', 1, 1, 120, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'RESPONSE_DATA.EXTRACT_FIELD.DATA', '响应 data 字段提取', 'RESPONSE_DATA', 'EXTRACT_FIELD', NULL, 'TARGET', NULL, '{"dataField":"data","dataType":"JSON","required":false}', '{"type":"OBJECT","required":false,"description":"响应data结构","properties":{"data":{"type":"JSON","required":false,"description":"data","x-role":"response_data"}}}', '7a211a77a03dc826903459b4a532d4908e0f44c58a688b3feac4db6875304323', 1, 1, 130, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'TARGET_PARAM_RULE.ENVELOPE_FORWARD.STANDARD', '目标入参请求结构-标准', 'TARGET_PARAM_RULE', 'ENVELOPE_FORWARD', NULL, NULL, NULL, '{"fields":[{"name":"code","type":"STRING","source":"request_param","required":true},{"name":"param","type":"STRING","source":"transform_task","required":false}]}', '{"type":"OBJECT","required":true,"description":"目标入参请求结构","properties":{"code":{"type":"STRING","required":true,"datasource":"request_param"},"param":{"type":"STRING","required":false,"datasource":"transform_task"}}}', '3bf128341ff0f08291efc9010d4072dea1e8e64fa1ef1368b5d056c2257a8b64', 1, 1, 140, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

INSERT INTO sys_schema_rule_template (id, template_code, template_name, schema_kind, skeleton_type, vendor_name, applicable_roles, applicable_rpc_types, skeleton_config, definition, definition_hash, builtin, version, sort, status, remark, created_by, created_at, updated_by, updated_at)
VALUES (@tpl_seq := @tpl_seq + 1, 'TARGET_PARAM_RULE.ENVELOPE_FORWARD.INTEGRATED', '目标入参请求结构-一体化', 'TARGET_PARAM_RULE', 'ENVELOPE_FORWARD', '金融服务平台', NULL, NULL, '{"fields":[{"name":"cstNo","type":"STRING","source":"environment_variable","required":true},{"name":"version","type":"STRING","source":"environment_variable","required":true},{"name":"platNo","type":"STRING","source":"environment_variable","required":false},{"name":"body","type":"OBJECT","required":false,"children":[{"name":"param","type":"STRING","source":"transform_task","required":true}]},{"name":"signType","type":"STRING","source":"environment_variable","required":false}]}', '{"type":"OBJECT","required":true,"description":"目标入参请求结构","properties":{"cstNo":{"type":"STRING","required":true,"datasource":"environment_variable"},"version":{"type":"STRING","required":true,"datasource":"environment_variable"},"platNo":{"type":"STRING","required":false,"datasource":"environment_variable"},"body":{"type":"OBJECT","required":false,"properties":{"param":{"type":"STRING","required":true,"datasource":"transform_task"}}},"signType":{"type":"STRING","required":false,"datasource":"environment_variable"}}}', 'bad6a844d5fa021844b3d2e0af348460299807228ebd9142ed79f0d34253a614', 1, 1, 150, 1, '内置模板，随仓库脚本升级', 'system', NOW(), 'system', NOW())
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), schema_kind = VALUES(schema_kind), skeleton_type = VALUES(skeleton_type),
  vendor_name = VALUES(vendor_name), applicable_roles = VALUES(applicable_roles), applicable_rpc_types = VALUES(applicable_rpc_types),
  skeleton_config = VALUES(skeleton_config), definition = VALUES(definition), definition_hash = VALUES(definition_hash),
  builtin = 1, sort = VALUES(sort), status = 1, remark = VALUES(remark), updated_by = 'system', updated_at = NOW();

-- ========== 3. 来源列回填（只写来源列，不改规则列 JSON；仅回填来源列为空的行） ==========
DROP TABLE IF EXISTS tmp_schema_rule_dict_map;
CREATE TABLE tmp_schema_rule_dict_map (dict_code varchar(200) NOT NULL PRIMARY KEY, template_code varchar(64) NOT NULL) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO tmp_schema_rule_dict_map (dict_code, template_code) VALUES
  ('request_schema_dataInfo', 'REQUEST_DATA.WRAP_KEY.DATA_INFO'),
  ('request_schema_dataList', 'REQUEST_DATA.WRAP_KEY.DATA_LIST'),
  ('request_schema_json', 'REQUEST_DATA.WHOLE.JSON'),
  ('request_schema_json_array', 'REQUEST_DATA.WHOLE.JSON_ARRAY'),
  ('response_schema_quota', 'RESPONSE_RESULT.STATUS_CODE.GENERAL'),
  ('response_schema_pinming', 'RESPONSE_RESULT.STATUS_CODE.PINMING'),
  ('response_schema_gtxd', 'RESPONSE_RESULT.STATUS_CODE.GTXD'),
  ('response_schema_ zhengcaiyun', 'RESPONSE_RESULT.STATUS_CODE.ZHENGCAIYUN'),
  ('response_schema_financial', 'RESPONSE_RESULT.MATCH_VALUE.FINANCIAL'),
  ('response_data_schema_json', 'RESPONSE_DATA.WHOLE.JSON'),
  ('response_data_schema_json_array', 'RESPONSE_DATA.WHOLE.JSON_ARRAY'),
  ('target_request_schema_normal', 'TARGET_PARAM_RULE.ENVELOPE_FORWARD.STANDARD'),
  ('target_request_schema_financial', 'TARGET_PARAM_RULE.ENVELOPE_FORWARD.INTEGRATED');

UPDATE sys_api a
  JOIN sys_dict d ON d.data_type = 'requestDataSchema' AND CAST(a.request_data_schema AS JSON) = CAST(d.data_value AS JSON)
  JOIN tmp_schema_rule_dict_map m ON m.dict_code = d.data_code
  JOIN sys_schema_rule_template t ON t.template_code = m.template_code
   SET a.request_data_schema_template_id = t.id
 WHERE a.request_data_schema IS NOT NULL AND a.request_data_schema <> '' AND a.request_data_schema_template_id IS NULL;

UPDATE sys_api a
  JOIN sys_dict d ON d.data_type = 'responseResultSchema' AND CAST(a.response_result_schema AS JSON) = CAST(d.data_value AS JSON)
  JOIN tmp_schema_rule_dict_map m ON m.dict_code = d.data_code
  JOIN sys_schema_rule_template t ON t.template_code = m.template_code
   SET a.response_result_schema_template_id = t.id
 WHERE a.response_result_schema IS NOT NULL AND a.response_result_schema <> '' AND a.response_result_schema_template_id IS NULL;

UPDATE sys_api a
  JOIN sys_dict d ON d.data_type = 'responseDataSchema' AND CAST(a.response_data_schema AS JSON) = CAST(d.data_value AS JSON)
  JOIN tmp_schema_rule_dict_map m ON m.dict_code = d.data_code
  JOIN sys_schema_rule_template t ON t.template_code = m.template_code
   SET a.response_data_schema_template_id = t.id
 WHERE a.response_data_schema IS NOT NULL AND a.response_data_schema <> '' AND a.response_data_schema_template_id IS NULL;

-- 响应模型中归不进任何旧字典项的存量写法，统一归入提示消息必填的通用模板。
UPDATE sys_api a
   SET a.response_result_schema_template_id = (SELECT t.id FROM sys_schema_rule_template t WHERE t.template_code = 'RESPONSE_RESULT.STATUS_CODE.GENERAL_REQUIRED_MESSAGE')
 WHERE a.response_result_schema IS NOT NULL AND a.response_result_schema <> '' AND a.response_result_schema_template_id IS NULL
   AND CAST(a.response_result_schema AS JSON) NOT IN (SELECT CAST(d.data_value AS JSON) FROM sys_dict d WHERE d.data_type = 'responseResultSchema' AND d.data_value IS NOT NULL);

UPDATE sys_transform_task k
  JOIN sys_dict d ON d.data_type = 'targetParamRuleSchema' AND CAST(k.target_param_rule_schema AS JSON) = CAST(d.data_value AS JSON)
  JOIN tmp_schema_rule_dict_map m ON m.dict_code = d.data_code
  JOIN sys_schema_rule_template t ON t.template_code = m.template_code
   SET k.target_param_rule_template_id = t.id
 WHERE k.target_param_rule_schema IS NOT NULL AND k.target_param_rule_schema <> '' AND k.target_param_rule_template_id IS NULL;

DROP TABLE tmp_schema_rule_dict_map;

-- ========== 4. 停用旧字典四个类型（只停用，不删除） ==========
UPDATE sys_dict SET status = 0 WHERE data_type IN ('requestDataSchema','responseResultSchema','responseDataSchema','targetParamRuleSchema');

-- ========== 5. 完成判定（期望 15、0、0、0） ==========
SELECT COUNT(*) AS builtin_enabled FROM sys_schema_rule_template WHERE builtin = 1 AND status = 1;
SELECT
  (SELECT COUNT(*) FROM sys_api WHERE request_data_schema IS NOT NULL AND request_data_schema <> '' AND request_data_schema_template_id IS NULL)
+ (SELECT COUNT(*) FROM sys_api WHERE response_result_schema IS NOT NULL AND response_result_schema <> '' AND response_result_schema_template_id IS NULL)
+ (SELECT COUNT(*) FROM sys_api WHERE response_data_schema IS NOT NULL AND response_data_schema <> '' AND response_data_schema_template_id IS NULL)
+ (SELECT COUNT(*) FROM sys_transform_task WHERE target_param_rule_schema IS NOT NULL AND target_param_rule_schema <> '' AND target_param_rule_template_id IS NULL)
  AS unbacked_rules;
SELECT COUNT(*) AS active_legacy_dict FROM sys_dict WHERE data_type IN ('requestDataSchema','responseResultSchema','responseDataSchema','targetParamRuleSchema') AND status = 1;
SELECT (SELECT COUNT(*) FROM sys_api) AS apis, (SELECT COUNT(*) FROM sys_transform_task) AS tasks;
