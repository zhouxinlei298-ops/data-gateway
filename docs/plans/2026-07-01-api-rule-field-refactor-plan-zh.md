# API 规则字段职责拆分改造计划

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

`sys_api` 应增加接口用途角色，用于约束接口能否作为 A 入站源接口或 B 出站目标接口。

如果业务规则明确任务只能配置 `A -> B`，不能配置 `B -> A`，那么接口资产本身需要声明用途角色，否则用户在任务配置时无法判断哪些接口可以选作 A，哪些接口可以选作 B。

方向关系应由 `sys_transform_task` 表达：

```text
source_api_id / source_app_id / source_model_code
  -> target_api_id / target_app_id / target_model_code

入站源接口
  -> 出站目标接口
```

因此：

- `sys_api` 保存接口用途角色，用于限制接口可以作为 A、B 或双向特殊角色。
- `请求数据来源` 和 `响应结果规则` 可以归属到 `sys_api`，作为接口自身契约；但按接口用途角色控制配置项展示和校验。
- `目标入参规则` 应迁移到 `sys_transform_task`，作为一次 A -> B 任务里的出站请求装配规则。

在一次 A -> B 链路中：

- A 是入站源接口，只需要使用 A 的 `请求数据来源`，用于从源请求中提取业务数据；A 的 `响应结果规则` 不参与本链路。
- B 是出站目标接口，只需要使用 B 的 `响应结果规则`，用于解析目标接口响应；B 的 `请求数据来源` 不参与本链路。
- `目标入参规则` 不属于 A 或 B 的 `sys_api`，属于 `sys_transform_task`，用于描述本次任务如何调用 B。

接口用途角色建议：

| 角色 | 编码 | 可被选为 A | 可被选为 B | 需要配置 |
| --- | --- | --- | --- | --- |
| 入站源接口 | `SOURCE` | 是 | 否 | 请求数据来源 |
| 出站目标接口 | `TARGET` | 否 | 是 | 响应结果规则 |
| 双向兼容接口 | `BOTH` | 是 | 是 | 请求数据来源、响应结果规则按使用场景配置 |

`BOTH` 主要用于历史数据迁移中无法单向判定的接口，或确实存在双向使用的特殊场景。新建接口默认应要求明确选择 `SOURCE` 或 `TARGET`。

## 目标术语

最终页面名称统一为：

| 当前字段 | 新页面名称 | 用户理解 |
| --- | --- | --- |
| `requestDataDefinition` | 请求数据来源 | 业务数据从请求体哪里取，例如 `dataInfo` 或整个请求体 |
| `requestStructureDefinition` | 目标入参规则 | 调用目标接口时，query/path/body/form/header 等入参如何组装 |
| `responseStructureDefinition` | 响应结果规则 | 从目标响应中识别成功状态、错误码、错误信息和结果数据 |

内部字段命名建议：

| 页面名称 | 推荐 Java 字段 | 推荐数据库列 | 推荐归属 |
| --- | --- | --- | --- |
| 接口用途角色 | `apiRole` | `api_role` | `sys_api` |
| 请求数据来源 | `requestDataSourceSchema` | `request_data_source_schema` | `sys_api` |
| 目标入参规则 | `targetParamRuleSchema` | `target_param_rule_schema` | `sys_transform_task` |
| 响应结果规则 | `responseResultRuleSchema` | `response_result_rule_schema` | `sys_api` |

本次改造要求一次性完成。历史数据迁移完成后，运行时代码只读写新字段，不再长期保留旧字段兜底读取。

## 规则标准定义

### 请求数据来源

归属：`sys_api`

适用角色：`SOURCE`、`BOTH`

当前旧字段：`requestDataDefinition`

推荐新字段：`requestDataSourceSchema`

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

推荐新字段：`TransformTask.targetParamRuleSchema`

职责：

- 描述本次任务调用 B 时，目标接口入参如何组装。
- 可以使用映射结果、环境变量、任务上下文、请求参数等来源。
- 后续需要支持 query/path/body/form/header 分组。

使用位置：

- `TransformTaskInstanceCreateApiFilter`：生成任务实例的目标请求数据。
- 后续结构化目标请求改造中，用于生成 `pathParams`、`queryParams`、`headers`、`body`、`formParams`。

边界：

- 它不是单个 API 的自身契约，而是 A -> B 任务关系里的出站请求装配规则。
- 它不应该继续配置在 `sys_api` 上。

### 响应结果规则

归属：`sys_api`

适用角色：`TARGET`、`BOTH`

当前旧字段：`responseStructureDefinition`

推荐新字段：`responseResultRuleSchema`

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
- 请求字段映射配置
- 响应字段映射配置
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
2. 新增新字段并回填历史数据。
3. 校验新字段数据完整性。
4. 应用发布切换成功后下线旧字段。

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

如果存在重复数据，需要先清洗，否则无法稳定回填 `source_api_id` 和 `target_api_id`。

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

### 2. 新增字段

`sys_api` 新增：

```sql
alter table sys_api
  add column api_role varchar(32) comment '接口用途角色：SOURCE-入站源接口，TARGET-出站目标接口，BOTH-双向兼容接口';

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

`sys_api.api_role` 回填：

```sql
update sys_api a
set api_role = 'BOTH'
where exists (
    select 1
    from sys_transform_task t
    where t.tenant_id = a.tenant_id
      and t.source_app_id = a.app_id
      and t.source_model_code = a.model_code
)
and exists (
    select 1
    from sys_transform_task t
    where t.tenant_id = a.tenant_id
      and t.target_app_id = a.app_id
      and t.target_model_code = a.model_code
);

update sys_api a
set api_role = 'SOURCE'
where api_role is null
  and exists (
      select 1
      from sys_transform_task t
      where t.tenant_id = a.tenant_id
        and t.source_app_id = a.app_id
        and t.source_model_code = a.model_code
  );

update sys_api a
set api_role = 'TARGET'
where api_role is null
  and exists (
      select 1
      from sys_transform_task t
      where t.tenant_id = a.tenant_id
        and t.target_app_id = a.app_id
        and t.target_model_code = a.model_code
  );

update sys_api
set api_role = 'BOTH'
where api_role is null;
```

说明：

- 同时被历史任务作为 A 和 B 使用的 API，迁移为 `BOTH`。
- 只被作为源接口使用的 API，迁移为 `SOURCE`。
- 只被作为目标接口使用的 API，迁移为 `TARGET`。
- 未被任务引用的历史 API 无法自动判断用途，迁移为 `BOTH`，后续由运营或管理员人工修正。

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
where api_role in ('SOURCE', 'BOTH')
  and (request_data_source_schema is null or request_data_source_schema = '');
```

校验 TARGET 接口是否具备响应结果规则：

```sql
select id, app_id, model_code
from sys_api
where api_role in ('TARGET', 'BOTH')
  and (response_result_rule_schema is null or response_result_rule_schema = '');
```

以上结果需要结合业务判断：

- `SOURCE` 缺少请求数据来源时，源请求业务数据无法稳定提取。
- `TARGET` 缺少响应结果规则时，目标响应无法稳定转换为统一 `R`。
- 若历史数据确实允许为空，需要在迁移脚本中写入明确的默认规则，而不是让字段保持空值。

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
- `sys_transform_task.target_param_rule_schema` 已完成回填。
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

保存接口直接切换为：

```text
sourceApiId + targetApiId
```

`sourceAppId`、`targetAppId`、`sourceModelCode`、`targetModelCode` 作为冗余展示、查询和导出字段，由 `sourceApiId`、`targetApiId` 回填生成，不作为新建任务的主输入。

### 2. 保存与校验

API 保存：

- 不再要求配置 `目标入参规则`。
- 必须选择 `接口用途角色`。
- `apiRole=SOURCE` 时，展示并校验 `请求数据来源`，隐藏或忽略 `响应结果规则`。
- `apiRole=TARGET` 时，展示并校验 `响应结果规则`，隐藏或忽略 `请求数据来源`。
- `apiRole=BOTH` 时，两类规则均可配置，主要用于历史兼容。

任务保存：

- 必须明确源接口和目标接口。
- 源接口必须满足 `apiRole in (SOURCE, BOTH)`。
- 目标接口必须满足 `apiRole in (TARGET, BOTH)`。
- 如果开启请求转换，必须配置请求字段映射。
- 如果目标 API 需要结构化调用，必须配置 `目标入参规则`。
- 校验 `sourceApiId` 与 `targetApiId` 属于当前租户。
- 回填 `sourceAppId`、`targetAppId`、`sourceModelCode`、`targetModelCode`，方便查询与导出。

### 3. 仓储与缓存

`ApiRepository.getApiDataByModelCode`：

- `ApiData` 新增新字段。
- 只读取新字段。
- API 缓存值需要包含新字段。

缓存清理：

- API 保存/更新后清理 API 资产缓存。
- 任务保存/更新后清理任务缓存、字段映射计划缓存和目标入参规则相关缓存。
- 导入 API 或任务后，先清理相关缓存，再重建新缓存。

建议新增缓存键版本：

```text
api-data:v2:{tenantId}:{appId}:{modelCode}
transform-task:v2:{tenantId}:{taskId}
```

### 4. 运行链路

#### 源请求阶段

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

语义：

```text
按目标入参规则生成最终目标请求。
```

#### RPC 执行阶段

短期：

- 继续读取 `TransformTaskInstanceDocument.targetData`。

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

- 接口用途角色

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
- `BOTH` 接口用于历史兼容或特殊双向场景。

### 任务管理页面

新增或强化：

- 源接口选择
- 目标接口选择
- 请求字段映射
- 响应字段映射
- 目标入参规则

`目标入参规则` 提示：

```text
配置调用目标接口时，query、path、body、form、header 等入参如何生成。
```

选择约束：

- 源接口下拉只展示 `SOURCE`、`BOTH`。
- 目标接口下拉只展示 `TARGET`、`BOTH`。

建议页面结构：

```text
基础信息
源接口
目标接口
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

任务导出：

- 输出 `sourceApiId` / `targetApiId`
- 输出 `targetParamRuleSchema`
- 保留 `sourceAppId`、`targetAppId`、`sourceModelCode`、`targetModelCode` 用于跨环境匹配

导入策略：

- 导入文件必须使用新字段。
- 历史导入文件如仍使用旧字段，必须在导入前执行一次性转换，转换为新字段后再入库。
- 导入后清理并重建 API/任务相关缓存。

## 参数位置分组对齐

该改造需要和 `QUERY`、`PATH`、`BODY`、`FORM` 运行时分组改造对齐。

推荐顺序：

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

写入策略：

- API 保存只写 `apiRole`、`requestDataSourceSchema`、`responseResultRuleSchema`。
- 任务保存只写 `sourceApiId`、`targetApiId`、`targetParamRuleSchema`。
- 后端不再写旧字段。

导入导出策略：

- 导出只包含新字段，标记 `schemaVersion=2`。
- 导入只接受新字段。
- 历史文件需要通过迁移转换器先转成 `schemaVersion=2`。

## 测试计划

### 单元测试

- API 新字段读取测试。
- 任务新字段读取测试。
- `请求数据来源` 根节点 `request_data` 平铺结构测试。
- `目标入参规则` 从任务读取测试。
- `响应结果规则` 读取测试。

### 集成测试

- 新数据只存在新字段，链路可执行。
- 历史数据迁移后，链路可执行。
- API 导入后缓存清理和重建正确。
- 任务导入后源/目标 API 能正确绑定。

### 回归测试

- POST JSON body 映射。
- GET query/path 映射。
- 响应成功判定。
- 响应错误码和错误信息提取。
- 任务重试和手动执行。

## 一次性发布步骤

### 1. 发布前准备

- 完成数据库备份。
- 执行迁移前唯一性和缺失 API 检查。
- 准备历史导入文件转换器，将旧字段转换为 `schemaVersion=2`。
- 准备缓存清理和重建脚本。
- 准备回滚脚本和备份恢复方案。

### 2. 停写窗口

- 暂停 API、任务、字段映射相关新增/编辑/导入操作。
- 确认没有正在执行的导入任务。
- 对运行中的转换任务按运维策略暂停或等待完成。

### 3. 数据库迁移

- 新增 `sys_api.api_role`、`request_data_source_schema`、`response_result_rule_schema`。
- 新增 `sys_transform_task.source_api_id`、`target_api_id`、`target_param_rule_schema`。
- 按历史任务关系回填 `apiRole`。
- 回填 `requestDataSourceSchema`、`responseResultRuleSchema`。
- 回填 `sourceApiId`、`targetApiId`。
- 回填 `targetParamRuleSchema`。
- 执行迁移后完整性校验。

### 4. 应用发布

- 后端实体、DTO、VO、转换器切换为新字段。
- 后端保存接口启用 `apiRole` 校验。
- 后端任务保存接口启用源/目标接口角色校验。
- 运行链路只读取新字段。
- 前端 API 页面按 `apiRole` 动态展示和提交规则字段。
- 前端任务页面按 `apiRole` 过滤源/目标接口。
- 导入导出切换为 `schemaVersion=2`。

### 5. 缓存重建

- 清理 API 资产缓存。
- 清理任务缓存。
- 清理字段映射计划缓存。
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
| 历史 API 角色推断错误 | 任务接口下拉过滤异常 | 迁移前后输出 `BOTH` 和未引用 API 清单，由管理员复核 |
| 目标入参规则迁移不完整 | 目标请求组装失败 | 删除旧列前执行完整性校验，缺失规则必须补默认规则或人工修复 |
| 前端仍提交旧字段 | 保存后配置丢失 | 发布前接口契约联调，后端拒绝未知旧字段或忽略并记录告警 |
| 缓存未刷新 | 运行时读到旧规则 | API/任务保存、导入后清理并重建缓存 |
| 迁移后发现严重问题 | 新旧字段无法同时运行 | 使用发布前备份回滚数据库，并回退应用版本 |
| GET 参数位置分组影响老链路 | GET 请求行为变化 | 本计划只完成规则字段职责拆分，参数位置分组按独立计划实施 |

## ADR

### ADR-001：`sys_api` 保存接口用途角色，但不保存任务方向

状态：接受

决策：

`sys_api` 增加 `apiRole`，表示接口用途角色：`SOURCE`、`TARGET`、`BOTH`。但一次具体的 A -> B 方向仍由 `sys_transform_task` 表达。

原因：

- 产品规则要求任务只能配置 A -> B，不能配置 B -> A。
- 新建接口时需要明确它属于源接口池还是目标接口池。
- 任务配置时需要用角色过滤可选接口，避免错误选择。
- `apiRole` 表达接口可用角色，`sys_transform_task` 表达具体绑定方向，二者职责不同。

### ADR-002：`目标入参规则` 迁移到 `sys_transform_task`

状态：接受

决策：

将 `requestStructureDefinition` 的真实职责迁移为任务侧 `targetParamRuleSchema`。

原因：

- 目标入参如何组装依赖 A -> B 任务上下文。
- 它需要使用映射结果、环境变量、任务字段等上下文。
- 用户在创建单个 API 时无法准确配置该规则。

### ADR-003：一次性迁移并下线旧字段

状态：接受

决策：

在同一发布窗口内完成新增字段、历史数据回填、应用切换、缓存重建、验证和旧字段删除。运行时代码只读写新字段，不保留长期旧字段兜底读取。

原因：

- 用户要求一次性改造完成。
- 长期保留旧字段会让字段语义继续混乱。
- 通过发布前备份、迁移校验和回滚脚本控制风险。

## 验收标准

- 新建 API 时，不再出现“请求结构定义”配置项。
- 新建 API 时，必须选择接口用途角色。
- `SOURCE` API 只配置“请求数据来源”。
- `TARGET` API 只配置“响应结果规则”。
- 新建任务时，可以明确选择源接口和目标接口。
- 源接口选择列表只出现 `SOURCE`、`BOTH`。
- 目标接口选择列表只出现 `TARGET`、`BOTH`。
- 新建任务时，可以配置“目标入参规则”。
- 历史任务完成迁移后仍能执行。
- 新任务只使用新字段也能执行。
- GET 目标接口可在后续分组改造中稳定支持 query/path 映射。
- API/任务导入导出后缓存刷新正确，运行时读取新配置。
