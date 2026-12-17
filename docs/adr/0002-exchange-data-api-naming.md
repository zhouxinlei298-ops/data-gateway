# 0002 - 开放接口命名演进：V4 exchangeData 与多 path 兼容

- 状态：已接受
- 日期：2026-12-11
- 影响范围：/openapi/** 开放接口、DataGatewayOperations SDK 契约、RequestSignatureVerifyApiFilter

## 背景

`/openapi/pushData`（V1/V2/V3）的动词「push」将网关的双向数据通道能力窄化为单向写入。实际实现中：

- 目标系统响应会经**解密 → responseTransform 字段映射 → 重加密**后返回调用方（`TransformTaskInstanceRpcResponseHandleApiFilter`）
- `HttpRpcExecutor` 支持 GET/POST/PUT/PATCH/DELETE 全方法（读场景真实存在）

即 pushData 是「通用数据操作 + 双向格式转换」代理，push 语义与网关本质（双向数据通道）存在张力。`exchangeData`（数据形态双向交换：源格式进、转换后出、响应转回可读格式）语义成立。

但三版本 URL 与 SDK 契约已被租户接入，重命名存量端点属 breaking change。

## 决策

1. V1–V4 四路径统一挂载到同一 `exchangeData` 实现（`@PostMapping` 多 path）：`/V4/exchangeData`（推荐新集成）、`/V3/pushData`（兼容别名）、`/V2/pushData`、`/pushData`（V1/V2 兼容路径）
2. 四个路径共用同一实现与请求体 DTO，行为完全一致；版本差异仅存在于签名校验（03 号 Filter 仅对 V3/V4 路径生效）
3. `RequestSignatureVerifyApiFilter` 验签路径判定由单常量扩展为集合 `SIGNATURE_REQUIRED_PATHS`（V3 推送 + V4 交换）；防绕过设计（matrix 参数 / 编码路径）保持
4. SDK `DataGatewayOperations` 新增 `exchangeData(appId, OpenApiV3DataRequest)` 契约方法（新增抽象方法）；`HttpDataGatewayOperations` 抽取私有 `exchange(appId, request, path)`，pushDataV3 与 exchangeData 均委托
5. 不重命名存量端点；后续版本演进沿用「新动词新 path + 验签白名单扩展」模式

## 后果

- 已接入租户零影响（旧路径全部保留）；新集成直接使用 `/openapi/V4/exchangeData`
- Controller 三个版本方法合并为一个 `exchangeData` 方法，日志标识统一为「第三方数据交换到数据网关」
- SDK 接口新增抽象方法：自定义实现 `DataGatewayOperations` 的接入方升级时需同步实现 `exchangeData`
- `/openapi/V3/pushData` 兼容别名长期保留，不做下线承诺
`
