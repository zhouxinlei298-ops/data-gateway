# docs/process/ — 架构图索引（archify 重绘版）

> **文档定位**　类型：可探索架构图产物索引 · 受众：开发 / 运维 / 排障人员 · 状态：活文档
>
> 本目录下的 7 张图由 `archify` 技能从 `docs/assets/` 的 drawio/SVG 源图重新设计渲染：保留源图的信息结构（层 / 节点 / 连接关系），视觉与交互由 archify Viewer 重新实现。**内容事实未增删**，真相源为 `data-gateway` 代码与 `docs/operations/*.md`（证据已在每张图的候选中逐节点挂接，pinned revision `a42bdb5147f569aa9b67c26f88ae8a434d2f59cb`，finalize 收据 `repositoryReferences: verified`）。**原 drawio/SVG 源图已废弃移除**，`docs/assets/` 目录已清空；新图的唯一维护入口即本目录（候选 JSON 保留于仓库根 `.archify/`，可复现）。

## 使用说明

- **HTML（主交付物）**：每张图是可探索的独立 HTML——浏览器直接打开即可，无需服务。右上角工具栏支持 **dark / light 主题切换**（太阳 / 月亮按钮）、**动效 Live / 静态 Still 切换**、**路径（Route）/ 透镜（Lens）**、缩放与搜索；节点支持语义护照（Passport）查看说明与源码证据（local-only 模式：显示路径与行号，不生成外链）。
- **布局说明**：链路全景、字段映射、工作流触发三张流程图为横向泳道布局，节点横向推进；源 drawio 中的竖排阶段框已按可读性重排（阶段语义保留在泳道标题与说明卡片中）。
- **SVG / PNG（静态导出）**：`export/<图名>.svg` 为 light 主题静态导出（README / 文档嵌入用）；`export/<图名>.png` 为同名 SVG 的 2x 高清位图。dark 主题静态 SVG 已在构建时同步导出验证（留存于 `.archify/<工作目录>/export-dark/`），双主题渲染均通过真实浏览器检查（browser-check + visual-check 双主题截图）。

## 图索引

| # | 图名 | 类型 | 交互 HTML | 静态导出 | 源图 | 真相源 |
|---|------|------|-----------|----------|------|--------|
| 1 | 业务架构图（价值流视图：接入 → 服务 → 核心流程 → 交付，支撑/资产/治理托底） | architecture | [business-architecture.html](./business-architecture.html) | [SVG](./export/business-architecture.svg) · [PNG](./export/business-architecture.png) | `（已移除）原 docs/assets/data-gateway-business-architecture.drawio` | 代码（DataController / SortedApiEnum / 各业务服务） |
| 2 | 技术架构图（数据面 Mono 链 · 管理面 MVC · 公共支撑） | architecture | [tech-architecture.html](./tech-architecture.html) | [SVG](./export/tech-architecture.svg) · [PNG](./export/tech-architecture.png) | `（已移除）原 docs/assets/data-gateway-tech-architecture.drawio` | 代码（filter 链 / executor / mapping / SDK）+ `CLAUDE.md` |
| 3 | /openapi/** 数据面：11 个 ApiFilter 执行链路（前置校验 → 转换与执行 → 响应组装 · 异步旁路 · 横切治理） | workflow | [apifilter-chain.html](./apifilter-chain.html) | [SVG](./export/apifilter-chain.svg) · [PNG](./export/apifilter-chain.png) | `（已移除）原 docs/assets/data-gateway-apifilter-chain.drawio` | `SortedApiEnum`（11 个 Filter 真实顺序）/ `TaskRuntimeDataProducer·Consumer` |
| 4 | 字段映射：从配置到执行（配置 → 存储 → 编译 → 插件分派 → 输出观测） | workflow | [field-mapping.html](./field-mapping.html) | [SVG](./export/field-mapping.svg) · [PNG](./export/field-mapping.png) | `（已移除）原 docs/assets/data-gateway-field-mapping.drawio` | `MappingPlanCompiler / MappingFieldStep / MappingModePluginRegistry` + 四插件 + 四实体 |
| 5 | 部署架构图（K8s Namespace data-gateway） | architecture | [deployment.html](./deployment.html) | [SVG](./export/deployment.svg) · [PNG](./export/deployment.png) | `（已移除）原 docs/assets/data-gateway-deployment.drawio` | `Dockerfile`（tini）/ `application.yaml`（:8090）/ `StartApplication`（单进程三面）/ `ci.yaml`；Ingress/HPA 编排细节以部署环境为准（仓库不含 manifests，图中卡片已注明） |
| 6 | pushData 全链路时序（V1 / V2 / V3，签名差异已标注） | sequence | [pushdata-sequence.html](./pushdata-sequence.html) | [SVG](./export/pushdata-sequence.svg) · [PNG](./export/pushdata-sequence.png) | `（已移除）原 docs/assets/data-gateway-pushdata-sequence.drawio` | `RedisNonceStore / HttpRpcExecutor / TaskRuntimeDataProducer(Consumer) / TaskRuntimeStoreService` |
| 7 | ApiFilter 工作流触发机制（三层判断决策流） | workflow | [api-filter-workflow.html](./api-filter-workflow.html) | [SVG](./export/api-filter-workflow.svg) · [PNG](./export/api-filter-workflow.png) | `（已移除）原 docs/assets/api-filter-workflow.svg` | `docs/operations/api-filter-workflow.md` + `WorkflowTriggerResolveApiFilter / WorkflowRuntime*(Route/Resolve/Idempotent/TaskNodeExecution/Bootstrap/Store/Progress)Service` |

## 内容事实边界（未实现的能力不画为已实现）

- 技术架构的九大业务域 = `interfaces/controller` 与 `application/service` 下的 `api / application / mapping / openapi / workflow / system / task / migration / oauth` 目录，逐一核实。
- 订单（order）功能已下线（由 `ApiFilterImplementationArchitectureTest.orderFeatureCodeHasBeenRemoved()` 守卫），所有图中不含 order 相关节点。
- 部署图中的 Kubernetes 编排对象（Ingress / Service ClusterIP / HPA / 探针）沿用源 drawio 声明；仓库内可验证的对应事实是镜像（`Dockerfile`，eclipse-temurin:21-jre + tini）、端口（`application.yaml` :8090）、单进程三面（`StartApplication`）与 SLS 采集（`application.yaml` 共享配置）。
- 第 7 张图与 `docs/operations/api-filter-workflow.md` 同步：Redis 短期幂等锁（setIfAbsent · TTL 30s）仅用于 START 首次创建实例的短窗口保护，最终幂等由运行态持久化的 Mongo upsert 兜底。

## 重建方式

候选 JSON 与 finalize / 导出收据保留在仓库根 `.archify/` 下（`<type>-<slug>-<时间戳>/`），可复现：

```bash
# 重新渲染验证（示例，图 3）
node ~/.claude/skills/archify/bin/archify.mjs finalize workflow \
  .archify/workflow-apifilter-chain-20261210-213140/apifilter-chain.json \
  data-gateway/docs/process/apifilter-chain.html \
  --repo-root data-gateway --quality showcase --json
```
