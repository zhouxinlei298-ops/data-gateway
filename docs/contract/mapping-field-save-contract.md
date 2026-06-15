# 字段映射保存契约

> **📌 文档定位**　类型：接口契约 · 受众：前后端联调 · 状态：活文档（随代码同步）· 真相源：代码（冲突时以代码为准）

## 公共约束

字段映射配置保存时，前端和后端都必须遵守以下公共必填项：

- `mappingMode`：取值模式，必须是 `SOURCE_VALUE`、`STATIC_VALUE`、`VALUE_MAPPING`、`ADVANCED` 之一。
- `sourceFieldId`：源字段 ID。静态值模式运行时不读取源字段，但当前表设计仍要求该字段必填。
- `targetFieldId`：目标字段 ID。

前端任务提交入口会在请求/响应映射开启时校验映射列表和每条映射的核心字段。后端新增和更新入口都会拒绝缺少公共必填项或非法 `mappingMode` 的请求，避免绕过前端直接写入无效映射。

## 字段归属边界

- API 字段定义表（`sys_api_request_field` / `sys_api_response_field`）只描述接口字段结构，不保存取值模式、值映射规则或其他任务级映射配置。
- 值映射规则 ID 归属于字段映射关系表（`sys_field_mapping.value_mapping_id`），由任务保存时的请求/响应字段映射配置产生。
- API 字段编辑页不展示、不提交 `valueMappingId`；任务字段映射配置页在 `VALUE_MAPPING` 取值模式下展示并提交 `valueMappingId`。
- 运行时请求映射和响应映射都通过 `requestMappingId` / `responseMappingId` 读取已保存的 `sys_field_mapping`，不能回退读取 API 字段定义上的旧值映射字段。

## 任务级提交校验

任务保存前，前端需要先完成任务级字段映射校验：

- `requestTransform = true` 时，`requestFieldMappingList` 至少一条。
- `responseTransform = true` 时，`responseFieldMappingList` 至少一条。
- 每条映射必须具备 `sourceFieldId`、`targetFieldId`、`mappingMode`。
- `STATIC_VALUE` 模式必须具备 `staticValue`。
- `VALUE_MAPPING` 模式必须具备 `valueMappingId`。
- 同一个请求/响应字段映射列表内不允许存在重复映射。
- 重复判断唯一键为 `targetFieldId + mappingMode + 当前取值模式有效配置`：
  - `SOURCE_VALUE`：`sourceFieldId`、`defaultRuleId`、`typeConversionRuleId`、`transformExpr`。
  - `STATIC_VALUE`：`staticValue`、`typeConversionRuleId`、`transformExpr`；不以 `sourceFieldId` 参与重复判断。
  - `VALUE_MAPPING`：`sourceFieldId`、`valueMappingId`。
  - `ADVANCED`：`sourceFieldId`、`defaultRuleId`、`conditionRuleId`、`composeRuleId`、`typeConversionRuleId`、`transformExpr`。

任务提交 payload 构建时还需要完成：

- `requestShouldReEncrypt` 从 `'1'` / `'0'` 转为布尔值。
- `responseShouldReEncrypt` 从 `'1'` / `'0'` 转为布尔值。
- `requestFieldMappingList` / `responseFieldMappingList` 每条记录都经过字段映射提交清洗。

## 取值模式契约

| 取值模式 | 前端允许提交 | 前端必须清理 | 后端保存 | 运行链路 |
| --- | --- | --- | --- | --- |
| `SOURCE_VALUE` 普通字段 | `sourceFieldId`、`targetFieldId`、`defaultRuleId`、`typeConversionRuleId`、`transformExpr` | `staticValue`、`defaultValue`、`valueMappingId`、`conditionRuleId`、`composeRuleId`、前端展示字段 | 保留默认值规则和类型转换规则，清空静态值、值映射、条件规则、合成规则 | 源字段取值 -> 默认值规则 -> 类型转换规则 -> 写入目标字段 |
| `STATIC_VALUE` 静态值 | `sourceFieldId`、`targetFieldId`、`staticValue`、`typeConversionRuleId`、`transformExpr` | `defaultValue`、`defaultRuleId`、`valueMappingId`、`conditionRuleId`、`composeRuleId`、前端展示字段 | 校验 `staticValue` 必填，保留静态值和类型转换规则，清空默认值、值映射、条件规则、合成规则 | 静态值 -> 类型转换规则 -> 写入目标字段 |
| `VALUE_MAPPING` 值映射 | `sourceFieldId`、`targetFieldId`、`valueMappingId` | `staticValue`、`defaultValue`、`defaultRuleId`、`conditionRuleId`、`composeRuleId`、`typeConversionRuleId`、`transformExpr`、前端展示字段 | 校验 `valueMappingId` 必填，只保留值映射规则 ID，清空其他规则和规则快照 | 源字段取值 -> 值映射规则 -> 写入目标字段 |
| `ADVANCED` 高级规则 | `sourceFieldId`、`targetFieldId`、`conditionRuleId`、`composeRuleId`、`defaultRuleId`、`typeConversionRuleId`、`transformExpr` | `staticValue`、`valueMappingId`、前端展示字段 | 保留高级模式支持的条件、合成、默认值、类型转换规则，并按规则模板生成保存快照 | 条件映射规则 -> 字段合成规则 -> 默认值规则 -> 类型转换规则 -> 写入目标字段 |

## 规则参数

- 规则模板参数的 `required` 由模板定义决定。
- 前端在选择规则后，按模板参数 `required` 渲染必填标识并校验具体参数。
- 后端保存时会基于规则模板校验参数是否已解析，并把实际规则配置写入 `transformExpr` 快照。
- 运行时使用 `sys_field_mapping`/`sys_mapping_rule` 保存的快照，不依赖 `sys_mapping_rule_template`。
- 请求映射和响应映射都必须通过 `requestMappingId` / `responseMappingId` 加载保存后的字段映射并进入 `MappingPluginPipeline`；目标 API 响应字段结构只用于响应转换前的结构配置校验，不替代任务保存的响应字段映射。

## 回归验证

前端提交清洗契约：

```bash
cd data-gateway-web
pnpm run test:field-mapping-contract
```

后端保存/更新契约：

```bash
mvn test -pl data-gateway-server -am -Dtest=TransformTaskServiceImplFieldMappingTest -Dsurefire.failIfNoSpecifiedTests=false
```

后端运行链路契约：

```bash
mvn test -pl data-gateway-server -am -Dtest=MappingPluginPipelineTest,DataTransformFieldMappingExecutorTest,TransformTaskInstanceRpcResponseHandleApiFilterTest -Dsurefire.failIfNoSpecifiedTests=false
```
