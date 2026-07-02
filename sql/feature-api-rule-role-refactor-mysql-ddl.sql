-- ============================================================
-- 文件：feature-api-rule-role-refactor-mysql-ddl.sql
-- 分支：feature/api-rule-role-refactor  |  数据库：MySQL  |  类型：DDL
-- 说明：API 规则字段职责拆分表结构变更（加列 / 唯一索引 / 删列）
-- 命名规则：{分支名}-{数据库类型}-{ddl|dml}.sql
-- ============================================================
--
-- 执行顺序（与 dml 文件配合，务必遵守）：
--   1. 执行本文件「Part 1」（新增字段 + 唯一索引）
--   2. 确认表结构已落库后，运行 code-generator 模块生成相关代码产物
--   3. 执行 feature-api-rule-role-refactor-mysql-dml.sql（历史数据回填与校验）
--   4. 应用发布并验证通过后，执行本文件「Part 2」（删除 sys_api 旧规则列）
-- ============================================================


-- ============================================================
-- Part 1：新增字段 + 唯一索引（第 1 步执行）
-- ============================================================

ALTER TABLE sys_api
    ADD COLUMN api_role varchar(32) NULL COMMENT 'API角色：SOURCE-入站源接口，TARGET-出站目标接口' AFTER api_type,
    ADD COLUMN request_data_source_schema text NULL COMMENT '请求数据来源' AFTER request_format,
    ADD COLUMN response_result_rule_schema text NULL COMMENT '响应结果规则' AFTER request_data_source_schema;

ALTER TABLE sys_transform_task
    ADD COLUMN source_api_id bigint NULL COMMENT '源API ID' AFTER source_app_name,
    ADD COLUMN target_api_id bigint NULL COMMENT '目标API ID' AFTER target_app_name,
    ADD COLUMN target_param_rule_schema text NULL COMMENT '目标入参规则' AFTER target_model_name;

-- 创建前必须确认以下查重 SQL 无结果：
-- select tenant_id, app_id, model_code, count(*) as cnt
-- from sys_api
-- group by tenant_id, app_id, model_code
-- having count(*) > 1;
ALTER TABLE sys_api
    ADD UNIQUE KEY uk_sys_api_tenant_app_model (tenant_id, app_id, model_code);


-- ============================================================
-- Part 2：删除旧列（应用发布并验证通过后执行）
-- ============================================================

ALTER TABLE sys_api
    DROP COLUMN request_data_definition,
    DROP COLUMN request_structure_definition,
    DROP COLUMN response_structure_definition;
