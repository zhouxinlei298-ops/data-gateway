# API 规则字段职责拆分改造计划（v2）

> 版本说明：本文档为 v2。相对 v1 的主要变更是去除 `BOTH` 角色及相关逻辑：接口用途角色只保留 `SOURCE`、`TARGET` 两个枚举；未引用 API 默认迁移为 `SOURCE`；明确不存在双向引用 API；`apiRole` 一经确定不可变更；`targetParamRuleSchema` 作为 `request_structure_definition` 的任务侧替代字段直接迁移，缺失时阻塞迁移；前端任务页面保留“选应用 + 模型”交互方式，但拆分源模型和目标模型。

## 背景

当前 `sys_api` 同时保存了三类 JSON Schema 风格字段：

| 当前字段 | 当前页面/注释含义 |
| --- | --- |
| `request_data_definition` / `requestDataDefinition` | 请求数据定义 |
| `request_structure_definition` / `requestStructureDefinition` | 请求结构定义 |
| `response_structure_definition` / `responseStructureDefinition` | 响应结构定义 |

这些名称过于接近，并且混合了两种不同层级的概念：

- `sys_api` 是接口资产，描述某个应用下某个 API 的自身契约。
- `sys_transform_task` 是链路关系，描述一次明确的 `A -> B` 转换任务。

在创建 `sys_api` 时，用户无法判断“请求结构定义”到底是源接口的结构，还是目标接口的最终入参结构。实际运行时，`requestStructureDefinition` 又依赖转换任务、环境变量、映射结果等上下文，这不是单条 API 资产自身能够完整决定的。

## 核心结论

`sys_api` 应增加接口用途角色，用于约束接口只能作为 A 入站源接口或 B 出站目标接口。

本次业务规则明确任务只能配置 `A -> B`，不能配置 `B -> A`，因此接口资产本身需要声明用途角色，否则用户在任务配置时无法判断哪些接口可以选作 A，哪些接口可以选作 B。

方向关系应由 `sys_transform_task` 表达：

```text
source_api_id / source_app_id / source_model_code
  -> target_api_id / target_app_id / target_model_code

入站源接口
  -> 出站目标接口
```

因此：

- `sys_api` 保存接口用途角色，用于限制接口只能作为 A 入站源接口或 B 出站目标接口。
- `请求数据来源` 和 `响应结果规则` 可以归属到 `sys_api`，作为接口自身契约；但按接口用途角色控制配置项展示和校验。
- `目标入参规则` 应迁移到 `sys_transform_task`，作为一次 A -> B 任务里的出站请求装配规则。

在一次 A -> B 链路中：

- A 是入站源接口，只需要使用 A 的 `请求数据来源`，用于从源请求中提取业务数据；A 的 `响应结果规则` 不参与本链路。
- B 是出站目标接口，只需要使用 B 的 `响应结果规则`，用于解析目标接口响应；B 的 `请求数据来源` 不参与本链路。
- `目标入参规则` 不属于 A 或 B 的 `sys_api`，属于 `sys_transform_task`，用于描述本次任务如何调用 B。

接口用途角色只保留两个枚举：

| 角色 | 编码 | 可被选为 A | 可被选为 B | 需要配置 |
| --- | --- | --- | --- | --- |
| 入站源接口 | `SOURCE` | 是 | 否 | 请求数据来源 |
| 出站目标接口 | `TARGET` | 否 | 是 | 响应结果规则 |

业务中不存在同一条 API 既被当源接口又被当目标接口引用的情况，因此不需要 `BOTH` 这样的双向兼容角色。新建接口必须明确选择 `SOURCE` 或 `TARGET`。

`apiRole` 一经确定不可变更。如果需要改变接口方向，必须新建一条 API，不允许修改已存在 API 的 `apiRole` 字段。

同一租户下 `sys_api(app_id, model_code)` 必须保持业务唯一。`apiRole` 只用于角色校验，不作为允许同一应用和模型编码创建多条 API 的区分维度。API 被任务引用后，不允许修改 `apiRole`、`appId`、`modelCode`，避免任务冗余字段与 API 引用不一致。

## 目标术语

最终页面名称统一为：

| 当前字段 | 新页面名称 | 用户理解 |
| --- | --- | --- |
| `requestDataDefinition` | 请求数据来源 | 业务数据从请求体哪里取，例如 `dataInfo` 或整个请求体 |
| `requestStructureDefinition` | 目标入参规则 | 调用目标接口时，query/path/body/form/header 等入参如何组装 |
| `responseStructureDefinition` | 响应结果规则 | 从目标响应中识别成功状态、错误码、错误信息和结果数据 |

内部字段命名：

| 页面名称 | Java 字段 | 数据库列 | 归属 |
| --- | --- | --- | --- |
| 接口用途角色 | `apiRole` | `api_role` | `sys_api` |
| 请求数据来源 | `requestDataSourceSchema` | `request_data_source_schema` | `sys_api` |
| 目标入参规则 | `targetParamRuleSchema` | `target_param_rule_schema` | `sys_transform_task` |
| 响应结果规则 | `responseResultRuleSchema` | `response_result_rule_schema` | `sys_api` |

本次改造要求一次性完成。历史数据迁移完成后，运行时代码只读写新字段，不再长期保留旧字段兜底读取。

## 规则标准定义

### 请求数据来源

归属：`sys_api`

适用角色：`SOURCE`

当前旧字段：`requestDataDefinition`

新字段：`requestDataSourceSchema`

职责：

- 描述源 API 请求体中，哪一段是业务数据。
- 在源请求进入网关后，从解密后的请求体中抽取真正参与映射的数据。
- 在 A -> B 链路中，只使用 A 的请求数据来源。

典型场景：业务数据包在 `dataInfo` 中。

```json
{
  "type": "OBJECT",
  "properties": {
    "dataInfo": {
      "type": "JSON",
      "x-role": "request_data",
      "required": true
    }
  }
}
```

如果没有 `dataInfo` 包装，业务数据完全平铺，则根节点标记为 `request_data`：

```json
{
  "type": "OBJECT",
  "x-role": "request_data",
  "properties": {
    "id": {
      "type": "STRING",
      "required": true
    },
    "name": {
      "type": "STRING",
      "required": true
    }
  }
}
```

使用位置：

- `RequestDataSchemaMappingApiFilter`：读取 A 的请求数据来源，生成 `GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY`。
- `GeneralDataSchemaDefinitionResolver.resolver2RequestData`：抽取业务请求体。

边界：

- 它只关心源请求中的业务数据在哪里。
- 它不表达目标接口入参如何生成。
- B 作为目标接口时，不使用 B 的请求数据来源。

### 目标入参规则

归属：`sys_transform_task`

适用关系：一次明确的 A -> B 任务

当前旧字段：`targetApi.requestStructureDefinition`

新字段：`TransformTask.targetParamRuleSchema`

职责：

- 描述本次任务调用 B 时，目标接口入参如何组装。
- 可以使用映射结果、环境变量、任务上下文、请求参数等来源。
- 后续需要支持 query/path/body/form/header 分组。
- 它是旧 `request_structure_definition` / `requestStructureDefinition` 的任务侧替代字段，只迁移字段归属，不改变原 schema 语义。
- 旧 `request_structure_definition` 为必填项；迁移后 `targetParamRuleSchema` 也必须非空。

使用位置：

- `TransformTaskInstanceCreateApiFilter`：生成任务实例的目标请求数据。
- 后续结构化目标请求改造中，用于生成 `pathParams`、`queryParams`、`headers`、`body`、`formParams`。

边界：

- 它不是单个 API 的自身契约，而是 A -> B 任务关系里的出站请求装配规则。
- 它不应该继续配置在 `sys_api` 上。

### 响应结果规则

归属：`sys_api`

适用角色：`TARGET`

当前旧字段：`responseStructureDefinition`

新字段：`responseResultRuleSchema`

职责：

- 描述目标 API 响应中，哪些字段代表状态码、状态消息、错误码、错误信息和结果数据。
- 把 B 的原始响应转换成平台统一的 `R` 结果。
- 在 A -> B 链路中，只使用 B 的响应结果规则。

典型角色：

| x-role | 语义 |
| --- | --- |
| `status_code` | 目标响应状态码 |
| `status_message` | 目标响应状态消息 |
| `error_code` | 目标响应业务错误码 |
| `error_message` | 目标响应错误信息 |
| `result_data` | 目标响应业务数据 |

使用位置：

- `TaskRpcExecutionService`：目标接口调用完成后，调用 `responseToResult` 转成统一结果。
- `TaskInstanceExecuteServiceImpl`：手动或补偿执行任务时，同样调用 `responseToResult`。
- `GeneralDataSchemaDefinitionResolver.responseToResult`：按规则解析响应。
- `FieldProcessor`：按字段角色填充 `R`。

边界：

- 它只处理 B 响应 body 的业务结果提取。
- 它不负责 HTTP transport 层状态码、重试策略和日志持久化。
- A 作为源接口时，不使用 A 的响应结果规则。

## A -> B 角色使用规则

以 `A -> B` 为例：

```text
A.sys_api.requestDataSourceSchema
  -> 提取源请求业务数据
  -> 执行字段映射
  -> sys_transform_task.targetParamRuleSchema
  -> 组装调用 B 的目标入参
  -> 调用 B
  -> B.sys_api.responseResultRuleSchema
  -> 解析目标响应结果
```

明确不使用的配置：

| 接口角色 | 不参与本链路的规则 | 原因 |
| --- | --- | --- |
| A 入站源接口 | A 的响应结果规则 | 网关接收 A 的请求，不调用 A 获取响应 |
| B 出站目标接口 | B 的请求数据来源 | 网关调用 B 时，入参由任务映射和目标入参规则生成，不从 B 的请求体中提取业务数据 |

因此，`sys_api` 中两个规则字段按 `apiRole` 使用，不要求每条 API 同时配置两类规则。

## 职责边界

### sys_api：接口资产

`sys_api` 只描述 API 自身稳定契约：

- 所属应用
- 接口用途角色
- 模型编码
- API 路径
- 请求方法
- 请求格式
- 请求字段
- 响应字段
- 请求数据来源
- 响应结果规则
- 加密状态、认证、限流等接口自身属性

`sys_api` 不保存“某次任务如何调用目标接口”的上下文规则。

### sys_transform_task：有向转换关系

`sys_transform_task` 描述一次明确的链路：

```text
源接口 A -> 目标接口 B
```

它负责保存：

- 源接口引用
- 目标接口引用
- 请求字段映射配置。请求映射归属本次 A -> B 任务，按 `taskId + REQUEST` 或 `requestMappingId` 识别，字段来源分别是 A 的请求字段和 B 的请求字段。
- 响应字段映射配置。响应映射归属本次 A -> B 任务，按 `taskId + RESPONSE` 或 `responseMappingId` 识别，字段来源分别是 B 的响应字段和 A 的响应字段。
- 目标入参规则
- 请求/响应是否加密处理
- 重试与启停状态

### 运行时职责

```mermaid
flowchart LR
    Inbound["源请求进入网关"] --> SourceApi["读取源 API"]
    SourceApi --> Extract["按 A 的请求数据来源提取业务数据"]
    Extract --> Mapping["执行请求字段映射"]
    Mapping --> Assemble["按任务的目标入参规则组装目标请求"]
    Assemble --> TargetApi["调用目标 API B"]
    TargetApi --> ResponseRule["按 B 的响应结果规则解析响应"]
    ResponseRule --> Result["生成统一结果"]
```

## 数据库一次性迁移改造

本次发布要求一次性完成历史数据迁移和运行时代码切换。数据库迁移分为同一发布窗口内的四个步骤：

1. 迁移前校验与备份。
2. 新增新字段和唯一索引，并回填历史数据。
3. 校验新字段数据完整性。
4. 应用发布切换成功后下线旧字段。

SQL 脚本必须按仓库约定独立放在 `data-gateway/sql/`，不放在 `docs/` 下；同一分支按 DDL/DML 拆分：

- DDL Part 1：新增字段、在重复数据清理后新增 `sys_api(tenant_id, app_id, model_code)` 唯一索引。
- DML：回填 `apiRole`、新规则字段、`sourceApiId`、`targetApiId`、`targetParamRuleSchema`。
- DDL Part 2：应用发布并验证通过后删除旧列。

涉及表结构变更时，必须先执行 DDL Part 1 并确认数据库结构已落库，再使用 `code-generator` 模块的 `MybatisPlusGenerator` 重新生成相关实体、DTO、VO、Mapper/Repository 等产物；不要手写替代生成产物。

### 1. 迁移前校验与备份

迁移前必须备份：

- `sys_api`
- `sys_transform_task`
- `sys_api_request_field`
- `sys_api_response_field`
- `sys_field_mapping`
- `sys_data_mapping`

迁移前检查同一租户下 API 唯一性：

```sql
select tenant_id, app_id, model_code, count(*) as cnt
from sys_api
group by tenant_id, app_id, model_code
having count(*) > 1;
```

如果存在重复数据，需要先清洗，否则无法稳定回填 `source_api_id` 和 `target_api_id`。本次改造不允许通过 `apiRole` 区分同一应用和模型编码下的多条 API。

当前表上已有 `idx_sys_api_app_id`、`idx_sys_api_tenant_id`、`idx_sys_api_tenant_app`、`idx_sys_api_model_code` 等普通索引。迁移前查重和清洗完成后，需要新增 `sys_api(tenant_id, app_id, model_code)` 唯一索引，把“同一租户下应用 + 模型唯一”这一任务解析前提落实到数据库层。唯一索引必须在重复数据清理完成后创建，避免因存量脏数据导致发布失败。

```sql
alter table sys_api
  add unique key uk_sys_api_tenant_app_model (tenant_id, app_id, model_code);
```

迁移前检查任务是否能匹配源/目标 API：

```sql
select t.id, t.task_id, t.source_app_id, t.source_model_code
from sys_transform_task t
left join sys_api a
  on a.tenant_id = t.tenant_id
 and a.app_id = t.source_app_id
 and a.model_code = t.source_model_code
where a.id is null;

select t.id, t.task_id, t.target_app_id, t.target_model_code
from sys_transform_task t
left join sys_api a
  on a.tenant_id = t.tenant_id
 and a.app_id = t.target_app_id
 and a.model_code = t.target_model_code
where a.id is null;
```

以上任一检查存在结果时，不能执行正式迁移。

迁移前检查目标 API 的旧 `request_structure_definition` 是否完整：

```sql
select t.id as task_pk,
       t.task_id,
       t.target_app_id,
       t.target_model_code,
       a.id as target_api_id
from sys_transform_task t
join sys_api a
  on a.tenant_id = t.tenant_id
 and a.app_id = t.target_app_id
 and a.model_code = t.target_model_code
where a.request_structure_definition is null
   or trim(a.request_structure_definition) = '';
```

`request_structure_definition` 是旧目标入参规则的必填项。以上检查存在结果时，说明历史目标 API 配置不完整，必须人工补齐或修正后才能执行正式迁移。

业务已确认不存在同一条 API 既被作为源接口又被作为目标接口引用的历史数据，因此本计划不增加双向引用 API 的阻塞校验，也不提供双向引用拆分脚本。

### 2. 新增字段

`sys_api` 新增：

```sql
alter table sys_api
  add column api_role varchar(32) comment 'API角色：SOURCE-入站源接口，TARGET-出站目标接口';

alter table sys_api
  add column request_data_source_schema text comment '请求数据来源';

alter table sys_api
  add column response_result_rule_schema text comment '响应结果规则';
```

`sys_transform_task` 新增：

```sql
alter table sys_transform_task
  add column source_api_id bigint comment '源API ID';

alter table sys_transform_task
  add column target_api_id bigint comment '目标API ID';

alter table sys_transform_task
  add column target_param_rule_schema text comment '目标入参规则';
```

### 3. 历史数据回填

`sys_api` 规则字段回填：

```sql
update sys_api
set request_data_source_schema = request_data_definition
where request_data_source_schema is null;

update sys_api
set response_result_rule_schema = response_structure_definition
where response_result_rule_schema is null;
```

`sys_api.api_role` 回填规则简化为两条：

- 被任意历史任务作为目标引用的 API → `TARGET`
- 其余 API（包含未被引用的 API）→ `SOURCE`

由于业务中不存在同一条 API 既被当源接口又被当目标接口引用的情况，迁移脚本不需要处理双向引用拆分逻辑。

```sql
-- 被任务作为目标引用的 API，迁移为 TARGET
update sys_api a
set api_role = 'TARGET'
where exists (
    select 1
    from sys_transform_task t
    where t.tenant_id = a.tenant_id
      and t.target_app_id = a.app_id
      and t.target_model_code = a.model_code
);

-- 其余 API（含未被任务引用的 API），一律迁移为 SOURCE
update sys_api
set api_role = 'SOURCE'
where api_role is null;
```

说明：

- 被历史任务作为目标引用的 API，迁移为 `TARGET`。
- 其余 API（含只被作为源接口使用、完全未被任务引用的 API），一律迁移为 `SOURCE`。
- 未被任何任务引用的历史 API，统一默认迁移为 `SOURCE`，后续由运营或管理员通过复核清单人工修正。
- 不存在双向引用 API，因此迁移脚本不处理双向引用拆分。

`sys_transform_task` 回填 API 引用：

```sql
update sys_transform_task t
join sys_api s
  on s.app_id = t.source_app_id
 and s.model_code = t.source_model_code
 and s.tenant_id = t.tenant_id
set t.source_api_id = s.id
where t.source_api_id is null;

update sys_transform_task t
join sys_api a
  on a.app_id = t.target_app_id
 and a.model_code = t.target_model_code
 and a.tenant_id = t.tenant_id
set t.target_api_id = a.id
where t.target_api_id is null;
```

`目标入参规则` 回填：

```sql
update sys_transform_task t
join sys_api a
  on a.app_id = t.target_app_id
 and a.model_code = t.target_model_code
 and a.tenant_id = t.tenant_id
set t.target_param_rule_schema = a.request_structure_definition
where t.target_param_rule_schema is null;
```

`target_param_rule_schema` 是 `request_structure_definition` 的任务侧替代字段，直接复制旧字段内容。由于旧字段是必填项，迁移脚本不生成默认规则；回填后仍为空的任务必须视为迁移失败并人工修复。

### 4. 迁移后完整性校验

校验 API 角色是否完成：

```sql
select id, tenant_id, app_id, model_code
from sys_api
where api_role is null;
```

校验任务 API 绑定是否完成：

```sql
select id, task_id
from sys_transform_task
where source_api_id is null
   or target_api_id is null;
```

校验 SOURCE 接口是否具备请求数据来源：

```sql
select id, app_id, model_code
from sys_api
where api_role = 'SOURCE'
  and (request_data_source_schema is null or trim(request_data_source_schema) = '');
```

校验 TARGET 接口是否具备响应结果规则：

```sql
select id, app_id, model_code
from sys_api
where api_role = 'TARGET'
  and (response_result_rule_schema is null or trim(response_result_rule_schema) = '');
```

校验任务目标入参规则是否完整：

```sql
select id, task_id
from sys_transform_task
where target_param_rule_schema is null
   or trim(target_param_rule_schema) = '';
```

以上结果需要结合业务判断：

- `SOURCE` 缺少请求数据来源时，源请求业务数据无法稳定提取。
- `TARGET` 缺少响应结果规则时，目标响应无法稳定转换为统一 `R`。
- 任务的 `targetParamRuleSchema` 直接由旧 `request_structure_definition` 回填。若校验仍有空值，说明旧必填配置缺失，必须人工修复，不能自动补默认值。

### 5. 下线旧字段

应用发布成功并通过回归验证后，在同一发布窗口内删除旧列：

```sql
alter table sys_api drop column request_data_definition;
alter table sys_api drop column request_structure_definition;
alter table sys_api drop column response_structure_definition;
```

下线前必须确认：

- `sys_api.request_data_source_schema` 已完成回填。
- `sys_api.response_result_rule_schema` 已完成回填。
- `sys_transform_task.target_param_rule_schema` 已完成回填且非空。
- 后端已不再读取旧字段。
- 前端已不再提交旧字段。
- 导入导出已切到新字段。

## 后端改造

### 1. 实体与 DTO

`Api` / `ApiDTO` / `ApiSaveDTO` / `ApiUpdateDTO` / `ApiVO`：

- 新增 `apiRole`
- 新增 `requestDataSourceSchema`
- 新增 `responseResultRuleSchema`
- 移除旧字段：
  - `requestDataDefinition`
  - `responseStructureDefinition`
  - `requestStructureDefinition`

`TransformTask` / `TransformTaskSaveDTO` / `TransformTaskUpdateDTO` / `TransformTaskVO` / `TransformTaskExportVO`：

- 新增 `sourceApiId`
- 新增 `targetApiId`
- 新增 `targetParamRuleSchema`
- `TransformTaskSaveDTO` / `TransformTaskUpdateDTO` 将当前单个 `modelCode` 拆分为 `sourceModelCode`、`targetModelCode`

`sourceAppId`、`targetAppId`、`sourceModelCode`、`targetModelCode` 仍是任务的主输入字段，由前端提交。后端分别按 `(sourceAppId, sourceModelCode)` 解析唯一源 API、按 `(targetAppId, targetModelCode)` 解析唯一目标 API，再校验 `apiRole`，回填 `sourceApiId`、`targetApiId`。`sourceApiId`、`targetApiId` 作为存储字段存在，用于运行时引用和缓存查询。

当前任务保存接口只有单个 `modelCode`，并将源、目标模型都写为同一个编码；本次改造必须同步调整任务保存、更新、编辑回显和字段映射组件契约，不能继续使用单 `modelCode` 表达 A -> B。

### 2. 保存与校验

API 保存：

- 不再要求配置 `目标入参规则`。
- 必须选择 `接口用途角色`，且取值只能是 `SOURCE` 或 `TARGET`。
- `apiRole=SOURCE` 时，展示并校验 `请求数据来源`，隐藏或忽略 `响应结果规则`。
- `apiRole=TARGET` 时，展示并校验 `响应结果规则`，隐藏或忽略 `请求数据来源`。
- 已存在的 API 不允许修改 `apiRole` 字段；如需改变方向，必须新建一条 API。后端保存接口需要校验：如果记录已存在，提交的 `apiRole` 与原值不一致时直接拒绝。
- 已被任务引用的 API 不允许修改 `appId`、`modelCode`、`apiRole`。如需调整接口方向或模型编码，必须新建 API 并重新配置任务。
- 同一租户下 `appId + modelCode` 必须业务唯一；保存 API 时需要校验重复，不能用 `apiRole` 作为允许重复记录的维度。
- 已被任务字段映射引用的 API 字段不允许删除，不允许修改会破坏映射的字段路径和字段类型。
- 删除或修改 `sys_api_request_field` 前，必须检查请求映射中 `sys_field_mapping.source_field_id` 和 `target_field_id` 对该字段 ID 的引用。
- 删除或修改 `sys_api_response_field` 前，必须检查响应映射中 `sys_field_mapping.source_field_id` 和 `target_field_id` 对该字段 ID 的引用。
- 若现有字段映射表无法从字段 ID 直接区分字段来源表，则删除、字段路径变更和字段类型变更前必须查询所有引用该字段 ID 的映射记录，并结合映射类型、任务源/目标 API 关系判定是否允许变更。

任务保存：

- 前端仍提交 `sourceAppId`、`sourceModelCode`、`targetAppId`、`targetModelCode`。
- 后端按 `(sourceAppId, sourceModelCode)` 解析唯一源 API，校验其 `apiRole = SOURCE`。
- 后端按 `(targetAppId, targetModelCode)` 解析唯一目标 API，校验其 `apiRole = TARGET`。
- 解析成功后回填 `sourceApiId`、`targetApiId`。
- 如果开启请求转换，必须配置请求字段映射。
- 必须配置 `目标入参规则`，保存到 `targetParamRuleSchema`。
- 校验 `sourceApiId` 与 `targetApiId` 属于当前租户。
- `sourceAppId`、`targetAppId`、`sourceModelCode`、`targetModelCode` 同时落库，方便查询与导出。

任务 API 候选查询：

- 新增接口 `POST /admin/api/filterList`，用于任务页源模型和目标模型候选加载。
- 请求参数包含 `appId`、`apiRole`、`status`。
- `appId` 必填；`apiRole` 必填且只能为 `SOURCE` 或 `TARGET`；`status` 使用现有启停状态枚举。
- 响应字段包含 `id`、`apiName`、`modelCode`、`modelName`、`apiRole`。
- 查询结果必须来自 `sys_api` 实例，不得来自 API 模型主数据。
- 源模型下拉调用时传 `apiRole=SOURCE`；目标模型下拉调用时传 `apiRole=TARGET`。
- 查询仍依赖框架自动租户条件；业务条件只显式包含 `appId`、`apiRole`、`status`。

字段映射保存：

- 请求映射和响应映射都属于任务关系，不再用单个模型编码表达映射归属。
- 本次发布不调整 `sys_data_mapping` 表结构，保留 `model_code` 作为展示和历史兼容字段。
- 请求映射写入 `sourceModelCode`，响应映射写入 `targetModelCode`。
- 运行时、导入和导出必须按 `requestMappingId`、`responseMappingId` 或 `taskId + mappingType` 关联映射，不得通过 `sys_data_mapping.model_code` 推断源/目标方向。

### 3. 仓储与缓存

`ApiRepository.getApiDataByModelCode`：

- `ApiData` 新增新字段。
- 只读取新字段。
- API 缓存值需要包含新字段。
- 仍按当前框架租户上下文下的 `(appId, modelCode)` 查询唯一 API；角色校验由任务保存、任务导入等调用侧完成。

缓存清理：

- API 保存/更新后清理 API 资产缓存。
- 任务保存/更新后清理任务缓存、字段映射计划缓存和目标入参规则相关缓存。
- 导入 API 或任务后，先清理相关缓存，再重建新缓存。
- 本次不升级缓存 key 版本，继续使用现有 `api_data`、`api`、`transform_task_list` 等缓存 key。
- 发布/迁移窗口必须清理旧缓存，避免旧缓存对象缺少新字段；应用切换后按新字段重新加载并重建缓存。

### 4. 运行链路

#### 源请求阶段

`RequestApplicationApiFilter`：

- 当前按 `appId + modelCode` 读取源 API。
- 改造后读取源 API 后必须校验 `sourceApi.apiRole = SOURCE`。
- 如果请求命中 `TARGET` API，应直接拒绝并提示该 API 不能作为开放网关入站源接口，避免后续链路因缺少请求数据来源才失败。

`RequestDataSchemaMappingApiFilter`：

- 当前读取 `sourceApi.requestDataDefinition`。
- 改为读取 `sourceApi.requestDataSourceSchema`。
- 不再兜底读取 `requestDataDefinition`。

语义：

```text
按 A 的请求数据来源，从源请求体中提取业务数据。
```

#### 请求映射阶段

`DataTransformFieldMappingExecutor`：

- 当前会读取 `targetApi.requestDataDefinition` 对映射结果做 body 包装。
- 目标态应改为：映射引擎只负责得到完整 mappedData，目标 body 包装与 query/path/form/header 组装由 `targetParamRuleSchema` 或参数位置分组逻辑负责。

#### 任务实例创建阶段

`TransformTaskInstanceCreateApiFilter`：

- 当前读取 `targetApi.requestStructureDefinition` 生成 `targetData`。
- 改为读取 `transformTask.targetParamRuleSchema`。
- 不再兜底读取 `targetApi.requestStructureDefinition`。
- 运行时不做默认值兜底逻辑；任务的 `targetParamRuleSchema` 由旧必填的 `request_structure_definition` 直接迁移而来，运行时直接读取。

语义：

```text
按目标入参规则生成最终目标请求。
```

#### RPC 执行阶段

短期：

- 继续读取 `TransformTaskInstanceDocument.targetData`。
- 本计划迁移配置表，不迁移历史 Mongo 任务实例文档 `TransformTaskInstanceDocument`。
- 已创建且已持久化 `targetData` 的历史实例继续按实例内 `targetData` 执行。
- 新创建的任务实例只从 `TransformTask.targetParamRuleSchema` 生成 `targetData`。
- 停写窗口内仍处于待执行状态、但缺少有效 `targetData` 的旧实例，按运维策略暂停、失败重试或人工补偿处理，不在运行时回退读取 `targetApi.requestStructureDefinition`。

中期：

- 增加结构化目标请求对象：

```json
{
  "pathParams": {},
  "queryParams": {},
  "headers": {},
  "body": {},
  "formParams": {}
}
```

长期：

- HTTP 执行器不再猜测 GET payload。
- 按 `pathParams` 替换 URL path。
- 按 `queryParams` 拼 query。
- 按 `body` 写 JSON body。
- 按 `formParams` 写 form body。

#### 响应处理阶段

`TaskRpcExecutionService` / `TaskInstanceExecuteServiceImpl`：

- 当前读取 `responseStructureDefinition`。
- 改为读取 `targetApi.responseResultRuleSchema`，即 B 的响应结果规则。
- 不再兜底读取 `responseStructureDefinition`。

语义：

```text
按 B 的响应结果规则，从目标响应中提取状态、错误和结果数据。
```

## 前端改造

### API 管理页面

新增：

- 接口用途角色（下拉只有 `SOURCE`、`TARGET` 两个选项）

移除或隐藏：

- 请求结构定义

保留并改名：

| 旧显示 | 新显示 |
| --- | --- |
| 请求数据定义 | 请求数据来源 |
| 响应结构定义 | 响应结果规则 |

表单提示：

- 接口用途角色：选择该接口用于接收源请求，还是用于调用目标系统。
- 请求数据来源：配置业务数据从请求体哪里取，例如 `dataInfo` 或整个请求体。
- 响应结果规则：配置响应中哪些字段表示成功状态、错误码、错误信息和结果数据。

页面说明：

- `SOURCE` 接口用于 A 入站源接口，只展示 `请求数据来源`。
- `TARGET` 接口用于 B 出站目标接口，只展示 `响应结果规则`。
- 编辑已有 API 时，接口用途角色不可修改；如需改变方向，请新建 API。
- 前端实现需要同步更新 `ApiConfig.vue`、`ApiFormModel.ts`、`pageconfig/api.json`、`views/interface-management/api-list/module/data-config.json`，移除 `requestStructureDefinition`、`requestDataDefinition`、`responseStructureDefinition` 旧字段引用，改为 `apiRole`、`requestDataSourceSchema`、`responseResultRuleSchema`。

### 任务管理页面

任务页面保留现有的“选应用 + 模型”交互方式，不改为直接选接口的下拉。

新增或强化：

- 源应用 + 源模型选择（沿用现有交互）
- 目标应用 + 目标模型选择（沿用现有交互）
- 请求字段映射
- 响应字段映射
- 目标入参规则

当前任务页面使用单个 `modelCode` 同时加载源字段和目标字段。本次改造需要拆分为 `sourceModelCode`、`targetModelCode`：

- `TaskEdit.vue` 表单模型移除单 `modelCode` 输入，改为源模型和目标模型两个选择项。
- `FieldMappingConfig.vue` 入参拆为 `sourceModelCode`、`targetModelCode`。
- 请求映射和响应映射均按 `sourceAppId + sourceModelCode` 加载源字段，按 `targetAppId + targetModelCode` 加载目标字段。
- 编辑回显时，分别回填 `sourceModelCode` 和 `targetModelCode`，不再把 `sourceModelCode` 写回单个 `modelCode`。
- 前端实现需要同步更新 `views/task-management/task-list/module/TaskEdit.vue`、`views/task-management/task-list/module/FieldMappingConfig.vue`，移除单 `modelCode` 契约并接入源/目标两个模型。

`目标入参规则` 提示：

```text
配置调用目标接口时，query、path、body、form、header 等入参如何生成。
```

选择约束：

- 源模型选择时，只展示所选源应用下 `apiRole = SOURCE` 的 API 模型。
- 目标模型选择时，只展示所选目标应用下 `apiRole = TARGET` 的 API 模型。
- 当前任务页面的模型下拉来自 `/admin/api-model/filterList`，该接口返回的是模型主数据，没有 `appId` 和 `apiRole` 维度，不能继续作为源/目标 API 候选来源。
- 新增任务 API 候选查询接口 `POST /admin/api/filterList`，按 `appId + apiRole + status` 返回可选 API 列表；前端源模型下拉请求 `apiRole=SOURCE`，目标模型下拉请求 `apiRole=TARGET`。
- 请求参数包含 `appId`、`apiRole`、`status`，`apiRole` 必填且只能是 `SOURCE` 或 `TARGET`，`status` 使用现有启停状态枚举。
- 响应字段包含 `id`、`apiName`、`modelCode`、`modelName`、`apiRole`。
- 候选项展示使用 API 名称和模型名称，提交值仍使用 `modelCode`，后端按 `(sourceAppId, sourceModelCode)`、`(targetAppId, targetModelCode)` 分别解析 API 并兜底校验角色。
- 后端保存时仍按 `apiRole` 做兜底校验：源应用 + 源模型解析出的 API 必须为 `SOURCE`，目标应用 + 目标模型解析出的 API 必须为 `TARGET`。
- 目标入参规则必填，提交为 `targetParamRuleSchema`。

页面结构：

```text
基础信息
源应用 + 源模型
目标应用 + 目标模型
请求映射
目标入参规则
响应映射
执行设置
```

### 导入导出

API 导出：

- 输出 `apiRole`
- 输出 `requestDataSourceSchema`
- 输出 `responseResultRuleSchema`
- 不再输出旧字段
- 同步更新 `ApiConfig.vue`、`ApiFormModel.ts`、`pageconfig/api.json`、`views/interface-management/api-list/module/data-config.json` 等前端类型、页面和配置驱动字段，移除旧字段引用。

任务导出：

- 输出 `targetParamRuleSchema`
- 保留 `sourceAppId`、`targetAppId`、`sourceModelCode`、`targetModelCode` 用于跨环境匹配
- 输出 `sourceApiId` / `targetApiId` 作为同环境参考信息，但导入时不得直接信任跨环境 ID
- 不再输出单个 `modelCode` 作为任务主模型字段。

导入策略：

- 导入文件必须使用新字段。
- 历史导入文件如仍使用旧字段，必须在导入前执行一次性转换，转换为新字段后再入库。
- 历史任务导入文件中的 `requestStructureDefinition` 需转换为任务侧 `targetParamRuleSchema`；缺失时导入失败并输出错误清单，不自动生成默认规则。
- 任务导入时以应用映射结果、`sourceModelCode`、`targetModelCode`、`apiRole` 重新解析 `sourceApiId`、`targetApiId`。导入文件中的 API ID 不参与跨环境匹配。
- 导入后清理并重建 API/任务相关缓存。

### 角色枚举与字典

- 后端新增 `ApiRoleEnum` 或等价常量，只允许 `SOURCE`、`TARGET`。
- API 保存、任务保存、导入转换器都必须校验 `apiRole` 合法值，非法值直接失败并提示。
- 前端新增接口用途角色字典，用于 API 管理页面下拉、任务候选查询参数和导入导出展示。

### 工作流配置

- 工作流配置保持现有全局 API 模型匹配模式。
- `WorkflowTriggerForm` 的入口模型候选继续来自 `/admin/api-model/filterList`，不按租户、应用、API 实例或 `apiRole` 过滤。
- `WorkflowConfigModal` 中 START 节点和普通节点的 API 模型候选继续来自 `/admin/api-model/filterList`。
- 工作流运行时继续使用 `sourceModelCode` 匹配当前节点；工作流模型选择不参与本次 SOURCE/TARGET 接口实例角色拆分。

### 关联计划同步

- `2026-07-01-request-param-location-runtime-plan-zh.md` 中的 `requestStructureDefinition` 术语需要同步改为任务侧 `targetParamRuleSchema`。
- 该关联计划中若提到 `requestDataDefinition` 对目标 body 包装的逻辑，应按本计划改为“字段映射输出 mappedData，目标入参组装由 `targetParamRuleSchema` 和后续参数位置分组负责”。
- 关联计划术语同步是发布准备闸口，必须在本计划开始实施前完成；未同步时不得进入开发联调和发布。

## 参数位置分组对齐

该改造需要和 `QUERY`、`PATH`、`BODY`、`FORM` 运行时分组改造对齐。

实施顺序：

1. 字段职责拆分。
2. 任务侧承载 `目标入参规则`。
3. 字段映射仍输出完整 mappedData。
4. 按目标字段 `location` 拆分 mappedData。
5. 生成结构化目标请求对象。
6. RPC 执行器按参数位置发送请求。

关键原则：

```text
先映射，再按目标字段位置拆分。
```

不要在映射前按 query/path/body/form 拆源数据，否则会破坏跨位置映射能力。

## 一次性切换策略

运行时读取规则：

| 语义 | 读取字段 |
| --- | --- |
| A 的请求数据来源 | `SourceApi.requestDataSourceSchema` |
| 目标入参规则 | `TransformTask.targetParamRuleSchema` |
| B 的响应结果规则 | `TargetApi.responseResultRuleSchema` |

开放网关入口读取源 API 后必须校验 `SourceApi.apiRole = SOURCE`，`TARGET` API 不允许作为 `/openapi/**` 入站源接口。

写入策略：

- API 保存只写 `apiRole`、`requestDataSourceSchema`、`responseResultRuleSchema`。
- 已存在 API 不允许修改 `apiRole`。
- 已被任务引用的 API 不允许修改 `appId`、`modelCode`、`apiRole`。
- 任务保存提交 `sourceAppId`、`sourceModelCode`、`targetAppId`、`targetModelCode`、`targetParamRuleSchema`，后端按 `(sourceAppId, sourceModelCode)` 解析 SOURCE API、按 `(targetAppId, targetModelCode)` 解析 TARGET API，并回填 `sourceApiId`、`targetApiId`。
- 后端不再写旧字段。

导入导出策略：

- 导出只包含新字段，不额外增加版本包装。
- 导入只接受新字段。
- 历史文件需要通过迁移转换器先转成新字段结构。

## 测试计划

### 单元测试

- API 新字段读取测试。
- 任务新字段读取测试。
- `请求数据来源` 根节点 `request_data` 平铺结构测试。
- `目标入参规则` 从任务读取测试。
- `响应结果规则` 读取测试。
- 已存在 API 修改 `apiRole` 被拒绝的测试。
- 已被任务引用的 API 修改 `appId`、`modelCode`、`apiRole` 被拒绝的测试。
- 已被字段映射引用的 API 字段删除、字段路径修改、字段类型修改被拒绝的测试。
- 任务保存缺失 `targetParamRuleSchema` 被拒绝的测试。
- 任务保存分别用 `(sourceAppId, sourceModelCode)`、`(targetAppId, targetModelCode)` 解析 API，并校验 SOURCE/TARGET 角色的测试。
- 开放网关入口命中 `TARGET` API 时被拒绝的测试。
- `ApiRoleEnum` / 角色字典非法值被拒绝的测试。
- `POST /admin/api/filterList` 缺失 `appId`、缺失或非法 `apiRole` 被拒绝的测试。
- `POST /admin/api/filterList` 按 `appId + apiRole + status` 返回 API 实例候选的测试。

### 集成测试

- 新数据只存在新字段，链路可执行。
- 历史数据迁移后，链路可执行。
- API 导入后缓存清理和重建正确。
- 任务导入后源/目标 API 能正确绑定。
- 缓存清理后运行时只读取包含新字段的 API/任务配置，不使用旧字段或旧缓存对象的测试。
- 按 `(sourceAppId, sourceModelCode)`、`(targetAppId, targetModelCode)` 解析唯一 API 并校验 `apiRole` 的测试。
- 迁移 SQL 校验覆盖重复 API 阻塞、缺失源/目标 API 阻塞、目标 API 旧 `request_structure_definition` 为 null 或空白字符串时阻塞、唯一索引创建前无重复数据。
- 历史任务目标 API 缺失 `request_structure_definition` 时迁移校验失败并输出清单。
- 任务页分别选择源模型和目标模型后，字段映射按两个模型加载字段。
- 任务页源模型候选列表只包含 `SOURCE` API，目标模型候选列表只包含 `TARGET` API。
- API 表单按 `apiRole` 动态展示 `请求数据来源` 或 `响应结果规则`，并不再提交旧字段。
- 任务导入时忽略跨环境 `sourceApiId` / `targetApiId`，按应用映射和模型编码重新解析 API。
- 工作流配置继续使用全局 API 模型候选，不按 `apiRole` 过滤。
- 历史 Mongo 任务实例文档已存在 `targetData` 时继续按实例数据执行，新实例只由 `TransformTask.targetParamRuleSchema` 生成目标请求。

### 回归测试

- POST JSON body 映射。
- GET query/path 映射。
- 响应成功判定。
- 响应错误码和错误信息提取。
- 任务重试和手动执行。

## 一次性发布步骤

### 1. 发布前准备

- 完成数据库备份。
- 执行迁移前 API 唯一性、缺失 API、目标 API 缺失 `request_structure_definition` 检查。
- 准备 `data-gateway/sql/` 下的 DDL Part 1、DML、DDL Part 2 脚本，并确认唯一索引只在重复 API 清理完成后创建。
- 准备历史导入文件转换器，将旧字段转换为新字段结构。
- 准备缓存清理和重建脚本。
- 准备回滚脚本和备份恢复方案。
- 同步参数位置分组关联计划中的旧字段术语，避免实施时继续引用 `requestStructureDefinition`。
- 梳理历史 Mongo 任务实例状态，确认待执行旧实例的暂停、重试或人工补偿策略。

### 2. 停写窗口

- 暂停 API、任务、字段映射相关新增/编辑/导入操作。
- 确认没有正在执行的导入任务。
- 对运行中的转换任务按运维策略暂停或等待完成。

### 3. 数据库迁移

- 新增 `sys_api.api_role`、`request_data_source_schema`、`response_result_rule_schema`。
- 新增 `sys_transform_task.source_api_id`、`target_api_id`、`target_param_rule_schema`。
- 在重复 API 清理完成后新增 `sys_api(tenant_id, app_id, model_code)` 唯一索引。
- DDL Part 1 执行并确认数据库结构落库后，运行 `code-generator` 模块的 `MybatisPlusGenerator` 生成相关代码产物。
- 按历史任务关系回填 `apiRole`：被任务作为目标引用的 → `TARGET`，其余 → `SOURCE`。
- 回填 `requestDataSourceSchema`、`responseResultRuleSchema`。
- 回填 `sourceApiId`、`targetApiId`。
- 从目标 API 的 `request_structure_definition` 回填 `targetParamRuleSchema`。
- 执行迁移后完整性校验。

### 4. 应用发布

- 后端实体、DTO、VO、转换器切换为新字段。
- 后端新增接口用途角色枚举或常量，并在 API 保存、任务保存、导入中统一校验。
- 后端保存接口启用 `apiRole` 校验，并禁止修改已存在 API 的 `apiRole`。
- 后端任务保存接口按 `(sourceAppId, sourceModelCode)` 解析 SOURCE API，按 `(targetAppId, targetModelCode)` 解析 TARGET API，并校验源/目标 API 角色。
- 开放网关入口读取源 API 后校验 `apiRole = SOURCE`，拒绝 `TARGET` API 作为入站入口。
- 运行链路只读取新字段。
- 前端 API 页面按 `apiRole` 动态展示和提交规则字段，编辑时锁定 `apiRole`。
- 前端 API 页面同步更新 `ApiConfig.vue`、`ApiFormModel.ts`、`pageconfig/api.json`、`views/interface-management/api-list/module/data-config.json`，移除旧字段引用。
- 前端任务页面拆分源模型和目标模型，改用按 `appId + apiRole` 过滤的 API 候选接口，并同步更新 `TaskEdit.vue`、`FieldMappingConfig.vue`。
- 工作流入口模型和 START 节点模型保持全局 API 模型候选，不接入 API 实例角色过滤。
- 导入导出切换为新字段结构，不额外增加版本包装。

### 5. 缓存重建

- 清理 API 资产缓存。
- 清理任务缓存。
- 清理字段映射计划缓存。
- 清理现有 `api_data`、`api`、`transform_task_list` 等旧缓存 key；本次不新增 v2 缓存 key。
- 重建 API 数据缓存。
- 重建任务相关缓存。

### 6. 验证通过后删除旧列

- 确认后端不再读取旧字段。
- 确认前端不再提交旧字段。
- 确认导入导出不再包含旧字段。
- 删除 `sys_api.request_data_definition`。
- 删除 `sys_api.request_structure_definition`。
- 删除 `sys_api.response_structure_definition`。

### 7. 恢复写入

- 恢复 API、任务、字段映射相关新增/编辑/导入操作。
- 恢复转换任务执行。
- 观察运行日志和任务执行结果。

## 风险与缓解

| 风险 | 影响 | 缓解 |
| --- | --- | --- |
| 未引用 API 默认设为 `SOURCE` 可能误判 | 该类 API 实际可能是目标接口，角色归属错误 | 迁移前后输出未引用 API 清单，由运营或管理员按复核清单人工修正 |
| 唯一索引创建前仍存在重复 API | DDL 执行失败，任务无法稳定解析唯一 API | 迁移前查重并清理重复数据，确认无重复后再创建 `uk_sys_api_tenant_app_model` |
| 目标入参规则迁移不完整 | 目标请求组装失败 | 迁移前检查目标 API 的 `request_structure_definition` 必填完整性；缺失时阻塞迁移并输出任务/API 清单 |
| 源/目标模型仍复用单 `modelCode` | 无法支持 A、B 模型编码不同的任务 | DTO、前端表单、字段映射组件同步拆分为 `sourceModelCode` 和 `targetModelCode` |
| 任务模型下拉仍使用 API 模型主数据 | 无法按应用和 `apiRole` 过滤，用户仍可能选错接口方向 | 任务页改用按 `appId + apiRole` 查询的 API 候选接口，不再直接使用 `/admin/api-model/filterList` |
| API 被任务引用后修改 app/model | 任务冗余字段和 API 引用不一致 | 被任务引用的 API 禁止修改 `appId`、`modelCode`、`apiRole` |
| API 字段被映射引用后被删除或改路径 | 字段映射悬空，任务运行失败 | 删除或修改请求字段、响应字段前，分别检查请求映射和响应映射里的 `source_field_id`、`target_field_id` 引用 |
| 历史 Mongo 待执行实例缺少有效 targetData | 切换后无法回退旧 API 字段生成目标请求 | 停写窗口内输出待执行实例清单，按运维策略暂停、失败重试或人工补偿 |
| 跨环境导入直接使用 API ID | `sourceApiId`、`targetApiId` 指向错误接口 | 导入时按应用映射和模型编码重新解析 API ID，导入文件 ID 仅作参考 |
| 工作流配置与任务配置候选来源混淆 | 工作流是全局模型编排，若误改为 API 实例候选会丢失跨租户/跨应用模型匹配能力 | 工作流配置继续使用 `/admin/api-model/filterList`，不按 `apiRole` 过滤；SOURCE/TARGET 过滤仅适用于任务配置 |
| 前端仍提交旧字段 | 保存后配置丢失 | 发布前接口契约联调，后端拒绝未知旧字段或忽略并记录告警 |
| 缓存未刷新 | 运行时读到旧规则或缺少新字段的旧对象 | API/任务保存、导入后清理并重建缓存；发布窗口清理 `api_data`、`api`、`transform_task_list` 等旧缓存 key |
| 迁移后发现严重问题 | 新旧字段无法同时运行 | 使用发布前备份回滚数据库，并回退应用版本 |
| GET 参数位置分组影响老链路 | GET 请求行为变化 | 本计划只完成规则字段职责拆分，参数位置分组按独立计划实施 |

## 关键假设

- 业务确认历史数据中不存在同一 API 同时作为源和目标引用的情况，因此文档不增加双向引用处理逻辑。
- 缓存 key 不做版本升级；发布窗口通过清理旧缓存消除旧对象结构影响。
- 唯一索引在存量重复数据清理完成后创建，避免发布时因脏数据直接失败。

## ADR

### ADR-001：`sys_api` 保存接口用途角色，但不保存任务方向

状态：接受

决策：

`sys_api` 增加 `apiRole`，表示接口用途角色，只包含两个枚举：`SOURCE`（入站源接口）、`TARGET`（出站目标接口）。一次具体的 A -> B 方向仍由 `sys_transform_task` 表达。

原因：

- 产品规则要求任务只能配置 A -> B，不能配置 B -> A。
- 新建接口时需要明确它属于源接口池还是目标接口池。
- 任务配置时需要用角色校验所选应用 + 模型，避免错误选择。
- 业务中不存在同一条 API 既被当源接口又被当目标接口引用的情况，因此不需要双向兼容角色。
- `apiRole` 表达接口固定用途角色，`sys_transform_task` 表达具体绑定方向，二者职责不同。

### ADR-002：`目标入参规则` 迁移到 `sys_transform_task`

状态：接受

决策：

将 `requestStructureDefinition` 的真实职责迁移为任务侧 `targetParamRuleSchema`。

原因：

- 目标入参如何组装依赖 A -> B 任务上下文。
- 它需要使用映射结果、环境变量、任务字段等上下文。
- 用户在创建单个 API 时无法准确配置该规则。
- `targetParamRuleSchema` 是旧 `requestStructureDefinition` 的任务侧替代字段，只迁移字段归属，不改变原 schema 语义。
- 旧 `request_structure_definition` 为必填项；历史任务迁移时缺失该配置必须阻塞迁移，运行时不做兜底。

### ADR-003：一次性迁移并下线旧字段

状态：接受

决策：

在同一发布窗口内完成新增字段、历史数据回填、应用切换、缓存重建、验证和旧字段删除。运行时代码只读写新字段，不保留长期旧字段兜底读取。

原因：

- 本次改造要求一次性完成。
- 长期保留旧字段会让字段语义继续混乱。
- 通过发布前备份、迁移校验和回滚脚本控制风险。

### ADR-004：`apiRole` 一经确定不可变更

状态：接受

决策：

`sys_api.api_role` 一经确定不可变更。已存在的 API 不允许修改 `apiRole` 字段，需要换方向时必须新建一条 API。

原因：

- 接口用途角色决定了该接口参与哪类链路、需要配置哪类规则、被哪些任务引用。
- 允许变更会破坏既有任务绑定的语义稳定性，并引发缓存和校验状态不一致。
- 新建 API 的成本远低于角色变更带来的歧义与风险。

### ADR-005：同一应用和模型编码下 API 保持业务唯一

状态：接受

决策：

同一租户下 `sys_api(tenant_id, app_id, model_code)` 保持数据库唯一。`apiRole` 只用于角色校验，不作为允许重复 API 的维度。后端按 `(sourceAppId, sourceModelCode)` 解析唯一源 API，按 `(targetAppId, targetModelCode)` 解析唯一目标 API 后，再校验其 `apiRole` 是否满足源/目标要求。

原因：

- 任务页面保留“选应用 + 模型”的交互方式，必须能稳定解析到唯一 API。
- `sourceApiId`、`targetApiId` 是从应用和模型编码回填得到的存储字段，不能依赖多条候选记录。
- 现有缓存键也按 `tenantId + appId + modelCode` 组织，允许重复会造成缓存歧义。

### ADR-006：任务配置候选来自 API 实例而不是 API 模型主数据

状态：接受

决策：

任务页面源模型和目标模型下拉不再直接使用 API 模型主数据接口。候选列表必须基于 API 实例查询，并按 `appId + apiRole + status` 过滤：源侧只返回 `SOURCE` API，目标侧只返回 `TARGET` API。

原因：

- API 模型主数据没有应用和接口用途角色维度，无法表达某个应用下哪些 API 可作为源或目标。
- 在配置阶段过滤候选项能减少错误选择，后端保存校验作为兜底。
- 保留“选应用 + 模型”的交互，但候选数据来源必须从模型主数据切换为 API 实例。

### ADR-007：跨环境导入按业务键重新解析 API ID

状态：接受

决策：

任务导入时不直接信任导入文件里的 `sourceApiId`、`targetApiId`。导入流程必须按应用映射结果、`sourceModelCode`、`targetModelCode` 和 `apiRole` 重新解析当前环境的源/目标 API ID。

原因：

- API ID 在不同环境中通常不一致。
- app/model/role 是跨环境更稳定的业务键。
- 重新解析可以避免导入后任务指向错误 API。

## 验收标准

- 新建 API 时，不再出现“请求结构定义”配置项。
- 新建 API 时，必须选择接口用途角色，且只能是 `SOURCE` 或 `TARGET`。
- `SOURCE` API 只配置“请求数据来源”。
- `TARGET` API 只配置“响应结果规则”。
- 编辑已有 API 时，接口用途角色不可修改。
- 已存在 API 提交修改 `apiRole` 时，后端拒绝保存。
- 已被任务引用的 API 提交修改 `appId`、`modelCode`、`apiRole` 时，后端拒绝保存。
- 已被字段映射引用的 API 字段提交删除、字段路径修改、字段类型修改时，后端拒绝保存或要求先解除引用。
- 新建任务配置源模型时，前端只展示 `SOURCE` API。
- 新建任务配置目标模型时，前端只展示 `TARGET` API。
- 任务页源模型和目标模型候选来自 API 实例查询，按所选应用和 `apiRole` 过滤，不再直接使用 API 模型主数据作为候选。
- `POST /admin/api/filterList` 按 `appId + apiRole + status` 返回 API 实例候选，源侧只返回 `SOURCE`，目标侧只返回 `TARGET`。
- 新建任务时，所选源应用 + 源模型解析出的 API 角色必须为 `SOURCE`。
- 新建任务时，所选目标应用 + 目标模型解析出的 API 角色必须为 `TARGET`。
- 新建任务时，必须配置“目标入参规则”。
- 历史任务迁移后，`targetParamRuleSchema` 已由目标 API 的 `request_structure_definition` 回填且非空。
- 目标 API 缺失旧 `request_structure_definition` 时，迁移校验失败并输出任务/API 清单。
- 任务保存和编辑页面使用 `sourceModelCode`、`targetModelCode` 两个模型字段，不再使用单个 `modelCode` 代表源/目标。
- `WorkflowTriggerForm` 入口模型候选继续来自全局 API 模型列表，不按 `apiRole` 过滤。
- `WorkflowConfigModal` START 节点和普通节点模型候选继续来自全局 API 模型列表，不按 `apiRole` 过滤。
- 任务导入时，`sourceApiId`、`targetApiId` 按当前环境重新解析，跨环境导入不直接使用文件中的 API ID。
- 非法 `apiRole` 枚举值在 API 保存、任务保存和导入时均被拒绝。
- 历史任务完成迁移后仍能执行。
- 新任务只使用新字段也能执行。
- GET 目标接口可在后续分组改造中稳定支持 query/path 映射。
- API/任务导入导出后缓存刷新正确，运行时读取新配置。
