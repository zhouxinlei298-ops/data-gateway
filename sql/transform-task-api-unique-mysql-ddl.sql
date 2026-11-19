-- =====================================================================
-- 转换任务业务键与API定义唯一性兜底
-- 背景：手工 save 入口缺少业务键查重与并发防护（导入链路已有校验），
--      同一对源/目标模型的转换任务可重复创建，数据面对每个匹配任务都执行
--      转换推送，导致下游重复数据；同应用同模型编码的API重复落库后，
--      getApiByModelCode 按 limit 1 随机命中。
-- 代码防线：TransformTaskServiceImpl#saveCheck/#updateCheck、
--          ApiServiceImpl#saveCheck/#updateCheck 均已补充查重；
--          save 捕获唯一索引冲突转友好提示。
-- 本脚本防线：数据库唯一索引，终结“校验与INSERT并发竞态”窗口。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 步骤 1：存量重复数据排查（只读，先执行确认结果）
-- 若查询结果非空，必须先人工合并/清理重复行，否则唯一索引创建失败。
-- ---------------------------------------------------------------------
-- SELECT tenant_id, source_app_id, source_model_code, target_app_id, target_model_code,
--        COUNT(*) AS cnt
--   FROM sys_transform_task
--  GROUP BY tenant_id, source_app_id, source_model_code, target_app_id, target_model_code
-- HAVING COUNT(*) > 1;

-- SELECT tenant_id, app_id, model_code, COUNT(*) AS cnt
--   FROM sys_api
--  GROUP BY tenant_id, app_id, model_code
-- HAVING COUNT(*) > 1;

-- ---------------------------------------------------------------------
-- 步骤 2：唯一索引（确认步骤 1 无重复数据后执行）
-- 说明：utf8mb4 下五列总长约 1.3KB（按常见 varchar 长度估算），低于
--      InnoDB 3072 字节限制；若实际列长更大导致超限，改用列前缀索引。
-- ---------------------------------------------------------------------
ALTER TABLE sys_transform_task
    ADD UNIQUE KEY uk_transform_task_biz_key
        (tenant_id, source_app_id, source_model_code, target_app_id, target_model_code);

ALTER TABLE sys_api
    ADD UNIQUE KEY uk_api_app_model (tenant_id, app_id, model_code);
