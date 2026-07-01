-- 字段类型规范化：移除 ARRAY_* 派生类型，集合由父字段 ARRAY + 子字段标量类型表达。
-- 执行目的：
--   1. 将历史 ARRAY_* 字段类型刷新为对应的真实标量类型；
--   2. 清理 fieldType 字典中的 ARRAY_* 选项。
-- 缓存清理标识：
--   1. 字段表直接更新绕过 ApiRepository.clearApiDataCache，需要清理 API 定义缓存：
--      data-gateway:api_data:*、data-gateway:api:*
--   2. 字典表直接更新绕过 DictRepository.delCache，需要清理字段类型字典缓存：
--      data-gateway:dict_data_type:fieldType、data-gateway:dict:*

BEGIN;

UPDATE sys_api_request_field
SET field_type = CASE field_type
                     WHEN 'ARRAY_STRING' THEN 'STRING'
                     WHEN 'ARRAY_NUMBER' THEN 'NUMBER'
                     WHEN 'ARRAY_BOOLEAN' THEN 'BOOLEAN'
                     WHEN 'ARRAY_BIG_DECIMAL' THEN 'BIG_DECIMAL'
                     WHEN 'ARRAY_LOCAL_DATE' THEN 'LOCAL_DATE'
                     WHEN 'ARRAY_LOCAL_DATE_TIME' THEN 'LOCAL_DATE_TIME'
                     ELSE field_type
    END
WHERE field_type IN ('ARRAY_STRING', 'ARRAY_NUMBER', 'ARRAY_BOOLEAN', 'ARRAY_BIG_DECIMAL', 'ARRAY_LOCAL_DATE', 'ARRAY_LOCAL_DATE_TIME');

UPDATE sys_api_response_field
SET field_type = CASE field_type
                     WHEN 'ARRAY_STRING' THEN 'STRING'
                     WHEN 'ARRAY_NUMBER' THEN 'NUMBER'
                     WHEN 'ARRAY_BOOLEAN' THEN 'BOOLEAN'
                     WHEN 'ARRAY_BIG_DECIMAL' THEN 'BIG_DECIMAL'
                     WHEN 'ARRAY_LOCAL_DATE' THEN 'LOCAL_DATE'
                     WHEN 'ARRAY_LOCAL_DATE_TIME' THEN 'LOCAL_DATE_TIME'
                     ELSE field_type
    END
WHERE field_type IN ('ARRAY_STRING', 'ARRAY_NUMBER', 'ARRAY_BOOLEAN', 'ARRAY_BIG_DECIMAL', 'ARRAY_LOCAL_DATE', 'ARRAY_LOCAL_DATE_TIME');

UPDATE sys_api_model_data
SET field_type = CASE field_type
                     WHEN 'ARRAY_STRING' THEN 'STRING'
                     WHEN 'ARRAY_NUMBER' THEN 'NUMBER'
                     WHEN 'ARRAY_BOOLEAN' THEN 'BOOLEAN'
                     WHEN 'ARRAY_BIG_DECIMAL' THEN 'BIG_DECIMAL'
                     WHEN 'ARRAY_LOCAL_DATE' THEN 'LOCAL_DATE'
                     WHEN 'ARRAY_LOCAL_DATE_TIME' THEN 'LOCAL_DATE_TIME'
                     ELSE field_type
    END
WHERE field_type IN ('ARRAY_STRING', 'ARRAY_NUMBER', 'ARRAY_BOOLEAN', 'ARRAY_BIG_DECIMAL', 'ARRAY_LOCAL_DATE', 'ARRAY_LOCAL_DATE_TIME');

COMMIT;
