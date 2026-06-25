
BEGIN;
INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202606190001, 'business', 'workflowBizType', '工作流业务类型', '工作流定义可选择的业务类型', 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_group WHERE code = 'workflowBizType' AND is_delete = 0
);

INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190002, '0', 'workflowBizType', 'PROJECT', '项目', 'PROJECT', 1, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict WHERE data_type = 'workflowBizType' AND data_value = 'PROJECT' AND is_delete = 0
);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202606190003, 'business', 'workflowTriggerType', '工作流触发类型', '工作流触发规则支持的触发类型', 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict_group WHERE code = 'workflowTriggerType' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190004, '0', 'workflowTriggerType', 'API_MODEL', 'API模型', 'API_MODEL', 1, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowTriggerType' AND data_value = 'API_MODEL' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190005, '0', 'workflowTriggerType', 'EVENT', '事件', 'EVENT', 2, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowTriggerType' AND data_value = 'EVENT' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190006, '0', 'workflowTriggerType', 'MANUAL', '手动', 'MANUAL', 3, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowTriggerType' AND data_value = 'MANUAL' AND is_delete = 0);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202606190007, 'business', 'workflowNodeType', '工作流任务节点类型', '工作流任务节点定义支持的节点类型', 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict_group WHERE code = 'workflowNodeType' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190008, '0', 'workflowNodeType', 'START', '开始', 'START', 1, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeType' AND data_value = 'START' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190009, '0', 'workflowNodeType', 'TASK', '任务', 'TASK', 2, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeType' AND data_value = 'TASK' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190010, '0', 'workflowNodeType', 'GATEWAY', '网关', 'GATEWAY', 3, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeType' AND data_value = 'GATEWAY' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190011, '0', 'workflowNodeType', 'END', '结束', 'END', 4, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeType' AND data_value = 'END' AND is_delete = 0);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202606190012, 'business', 'workflowRunMode', '工作流运行模式', '工作流任务节点运行模式', 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict_group WHERE code = 'workflowRunMode' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190013, '0', 'workflowRunMode', 'SYNC', '同步', 'SYNC', 1, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowRunMode' AND data_value = 'SYNC' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190014, '0', 'workflowRunMode', 'ASYNC', '异步', 'ASYNC', 2, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowRunMode' AND data_value = 'ASYNC' AND is_delete = 0);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202606190015, 'business', 'workflowFailStrategy', '工作流失败策略', '工作流任务节点失败后的推进策略', 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict_group WHERE code = 'workflowFailStrategy' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190016, '0', 'workflowFailStrategy', 'STOP', '停止', 'STOP', 1, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowFailStrategy' AND data_value = 'STOP' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190017, '0', 'workflowFailStrategy', 'CONTINUE', '继续', 'CONTINUE', 2, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowFailStrategy' AND data_value = 'CONTINUE' AND is_delete = 0);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202606190026, 'business', 'workflowInstanceStatus', '工作流实例状态', '工作流实例运行状态', 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict_group WHERE code = 'workflowInstanceStatus' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190027, '0', 'workflowInstanceStatus', 'RUNNING', '运行中', 'RUNNING', 1, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowInstanceStatus' AND data_value = 'RUNNING' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190028, '0', 'workflowInstanceStatus', 'SUCCESS', '成功', 'SUCCESS', 2, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowInstanceStatus' AND data_value = 'SUCCESS' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190029, '0', 'workflowInstanceStatus', 'FAILED', '失败', 'FAILED', 3, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowInstanceStatus' AND data_value = 'FAILED' AND is_delete = 0);

INSERT INTO sys_dict_group (id, type, code, name, describe_, status, is_delete, created_at, updated_at)
SELECT 202606190030, 'business', 'workflowNodeInstanceStatus', '工作流任务节点实例状态', '工作流任务节点实例运行状态', 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict_group WHERE code = 'workflowNodeInstanceStatus' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190031, '0', 'workflowNodeInstanceStatus', 'WAITING', '等待依赖', 'WAITING', 1, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeInstanceStatus' AND data_value = 'WAITING' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190032, '0', 'workflowNodeInstanceStatus', 'READY', '待执行', 'READY', 2, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeInstanceStatus' AND data_value = 'READY' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190033, '0', 'workflowNodeInstanceStatus', 'RUNNING', '运行中', 'RUNNING', 3, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeInstanceStatus' AND data_value = 'RUNNING' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190034, '0', 'workflowNodeInstanceStatus', 'SUCCESS', '成功', 'SUCCESS', 4, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeInstanceStatus' AND data_value = 'SUCCESS' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190035, '0', 'workflowNodeInstanceStatus', 'FAILED', '失败', 'FAILED', 5, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeInstanceStatus' AND data_value = 'FAILED' AND is_delete = 0);
INSERT INTO sys_dict (id, parent_id, data_type, data_code, data_name, data_value, sort, status, is_delete, created_at, updated_at)
SELECT 202606190036, '0', 'workflowNodeInstanceStatus', 'SKIPPED', '已跳过', 'SKIPPED', 6, 1, 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM sys_dict WHERE data_type = 'workflowNodeInstanceStatus' AND data_value = 'SKIPPED' AND is_delete = 0);

INSERT INTO sys_workflow_definition (id, workflow_key, workflow_name, biz_type, version, orchestration_enabled, status, created_at, updated_at) VALUES (2068869436156674050, 'project_workflow', '工程项目工作流', 'PROJECT', 1, 0, 1, '2026-06-22 09:31:26', '2026-06-22 09:31:26');
INSERT INTO sys_workflow_definition (id, workflow_key, workflow_name, biz_type, version, orchestration_enabled, status, created_at, updated_at) VALUES (2068883782001864706, 'purchase_project_workflow', '采购项目工作流', 'PROJECT', 1, 0, 1, '2026-06-22 10:28:26', '2026-06-22 10:28:26');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966772999798784, 2068869436156674050, 'xe_push_project_section', '项目标段信息推送（工程）', 'START', 'xe_push_project_section', '项目标段信息推送（工程）', 'SYNC', NULL, 1, 'CONTINUE', 1, 1, '2026-06-24 19:48:00', '2026-06-24 19:48:00');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966772999798789, 2068869436156674050, 'jy_push_trading_node', '交易节点新增/变更', 'TASK', 'jy_push_trading_node', '交易节点新增/变更', 'SYNC', NULL, 1, 'CONTINUE', 2, 1, '2026-06-22 09:32:46', '2026-06-22 09:32:46');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966772999798791, 2068869436156674050, 'jy_push_trading_notice', '交易公告新增（待审批推送）', 'TASK', 'jy_push_trading_notice', '交易公告新增（待审批推送）', 'SYNC', NULL, 1, 'CONTINUE', 3, 1, '2026-06-22 09:35:12', '2026-06-22 09:35:12');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966772999798793, 2068869436156674050, 'xe_push_trading_notice_approval', '交易公告审批完成通知', 'TASK', 'xe_push_trading_notice_approval', '交易公告审批完成通知', 'SYNC', NULL, 1, 'CONTINUE', 4, 1, '2026-06-22 09:36:11', '2026-06-22 09:36:11');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966772999798795, 2068869436156674050, 'jy_push_bid_opening', '开标信息推送', 'TASK', 'jy_push_bid_opening', '开标信息推送', 'SYNC', NULL, 1, 'CONTINUE', 5, 1, '2026-06-22 09:36:39', '2026-06-22 09:36:39');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966876087287808, 2068869436156674050, 'jy_push_expert_consultation', '评审咨询会信息推送', 'TASK', 'jy_push_expert_consultation', '评审咨询会信息推送', 'SYNC', NULL, 1, 'CONTINUE', 6, 1, '2026-06-22 09:36:55', '2026-06-22 09:36:55');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966876087287812, 2068869436156674050, 'jy_push_expert', '评审人员信息推送', 'TASK', 'jy_push_expert', '评审人员信息推送', 'SYNC', NULL, 1, 'CONTINUE', 7, 1, '2026-06-22 09:37:48', '2026-06-22 09:37:48');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966876087287833, 2068869436156674050, 'jy_push_expert_result', '评审结果信息推送', 'TASK', 'jy_push_expert_result', '评审结果信息推送', 'SYNC', NULL, 1, 'CONTINUE', 8, 1, '2026-06-22 09:38:04', '2026-06-22 09:38:04');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966935868702720, 2068869436156674050, 'jy_push_expert_result_details', '评审结果明细信息推送', 'TASK', 'jy_push_expert_result_details', '评审结果明细信息推送', 'SYNC', NULL, 1, 'CONTINUE', 9, 1, '2026-06-22 09:38:22', '2026-06-22 09:38:22');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966935868702733, 2068869436156674050, 'jy_push_project_abnormal', '交易异常信息推送', 'TASK', 'jy_push_project_abnormal', '交易异常信息推送', 'SYNC', NULL, 1, 'CONTINUE', 10, 1, '2026-06-22 09:39:49', '2026-06-22 09:39:49');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069966935868702743, 2068869436156674050, 'xe_push_project_contract', '合同备案信息推送', 'END', 'xe_push_project_contract', '合同备案信息推送', 'SYNC', NULL, 1, 'CONTINUE', 12, 1, '2026-06-22 09:57:37', '2026-06-22 09:57:37');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967177951473664, 2068883782001864706, 'xe_push_project_section_procurement', '项目标段信息推送（采购）', 'START', 'xe_push_project_section_procurement', '项目标段信息推送（采购）', 'SYNC', NULL, 0, 'CONTINUE', 1, 1, '2026-06-24 19:47:38', '2026-06-24 19:47:38');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967177951473665, 2068883782001864706, 'jy_push_trading_node', '交易节点新增/变更', 'TASK', 'jy_push_trading_node', '交易节点新增/变更', 'SYNC', NULL, 1, 'CONTINUE', 2, 1, '2026-06-22 09:32:46', '2026-06-22 09:32:46');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967177951473666, 2068883782001864706, 'jy_push_trading_notice', '交易公告新增（待审批推送）', 'TASK', 'jy_push_trading_notice', '交易公告新增（待审批推送）', 'SYNC', NULL, 1, 'CONTINUE', 3, 1, '2026-06-22 09:35:12', '2026-06-22 09:35:12');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967177951473667, 2068883782001864706, 'xe_push_trading_notice_approval', '交易公告审批完成通知', 'TASK', 'xe_push_trading_notice_approval', '交易公告审批完成通知', 'SYNC', NULL, 1, 'CONTINUE', 4, 1, '2026-06-22 09:36:11', '2026-06-22 09:36:11');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967177951473668, 2068883782001864706, 'jy_push_bid_opening', '开标信息推送', 'TASK', 'jy_push_bid_opening', '开标信息推送', 'SYNC', NULL, 1, 'CONTINUE', 5, 1, '2026-06-22 09:36:39', '2026-06-22 09:36:39');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967177951473669, 2068883782001864706, 'jy_push_expert_consultation', '评审咨询会信息推送', 'TASK', 'jy_push_expert_consultation', '评审咨询会信息推送', 'SYNC', NULL, 1, 'CONTINUE', 6, 1, '2026-06-22 09:36:55', '2026-06-22 09:36:55');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967256066138112, 2068883782001864706, 'jy_push_expert', '评审人员信息推送', 'TASK', 'jy_push_expert', '评审人员信息推送', 'SYNC', NULL, 1, 'CONTINUE', 7, 1, '2026-06-22 09:37:48', '2026-06-22 09:37:48');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967256066138113, 2068883782001864706, 'jy_push_expert_result', '评审结果信息推送', 'TASK', 'jy_push_expert_result', '评审结果信息推送', 'SYNC', NULL, 1, 'CONTINUE', 8, 1, '2026-06-22 09:38:04', '2026-06-22 09:38:04');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967256066138114, 2068883782001864706, 'jy_push_expert_result_details', '评审结果明细信息推送', 'TASK', 'jy_push_expert_result_details', '评审结果明细信息推送', 'SYNC', NULL, 1, 'CONTINUE', 9, 1, '2026-06-22 09:38:22', '2026-06-22 09:38:22');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967256066138115, 2068883782001864706, 'jy_push_project_abnormal', '交易异常信息推送', 'TASK', 'jy_push_project_abnormal', '交易异常信息推送', 'SYNC', NULL, 1, 'CONTINUE', 10, 1, '2026-06-22 09:39:49', '2026-06-22 09:39:49');
INSERT INTO sys_workflow_task_node (id, workflow_id, node_key, node_name, node_type, source_model_code, source_model_name, run_mode, retry_policy, timeout_seconds, fail_strategy, sort, status, created_at, updated_at) VALUES (2069967256066138116, 2068883782001864706, 'xe_push_project_contract', '合同备案信息推送', 'END', 'xe_push_project_contract', '合同备案信息推送', 'SYNC', NULL, 1, 'CONTINUE', 12, 1, '2026-06-22 09:57:37', '2026-06-22 09:57:37');
INSERT INTO sys_workflow_trigger (id, workflow_id, trigger_type, start_model_code, trigger_node_key, business_key_code, business_key_name, business_key_expr, business_object_name_code, business_object_name, business_object_name_expr, match_condition, priority, status, created_at, updated_at) VALUES (2068883171936153602, 2068869436156674050, 'API_MODEL', 'xe_push_project_section', 'xe_push_project_section', 'projectCode', '项目编码', '$.projectCode', 'projectName', '项目名称', '$.projectName', NULL, 0, 1, '2026-06-22 10:26:01', '2026-06-24 19:48:00');
INSERT INTO sys_workflow_trigger (id, workflow_id, trigger_type, start_model_code, trigger_node_key, business_key_code, business_key_name, business_key_expr, business_object_name_code, business_object_name, business_object_name_expr, match_condition, priority, status, created_at, updated_at) VALUES (2069745522616852482, 2068883782001864706, 'API_MODEL', 'xe_push_project_section_procurement', 'xe_push_project_section_procurement', 'projectCode', '项目编码', '$.projectCode', 'projectName', '项目名称', '$.projectName', NULL, 0, 1, '2026-06-24 19:32:41', '2026-06-24 19:47:38');
COMMIT;
