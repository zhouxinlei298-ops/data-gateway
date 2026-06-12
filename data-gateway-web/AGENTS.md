# AGENTS.md

本文档为代码代理和维护者提供在本仓库中安全工作的项目级上下文。

## 项目概览

`data-gateway-web` 是“数据网关”的 Vue 3 后台管理前端。项目基于 `vue-admin-arco` 改造，主要技术栈包括：

- Vue 3 + Vite + TypeScript
- Arco Design Vue
- Pinia
- Vue Router
- `@sparkzxl/ui-components`
- `@sparkzxl/shared-types`

本仓库更偏业务壳层：路由、页面、页面配置、API 封装、布局和项目特定组件。大量可复用 UI、请求封装和共享类型位于相邻包源码中：

- `/Users/zhouxinlei/IdeaProjects/web/apollo-user-web/packages/ui-components`
- `/Users/zhouxinlei/IdeaProjects/web/apollo-user-web/packages/shared-types`

共享组件和类型在本项目中的详细用法见 `docs/ui-components-usage.md`。

## 常用命令

默认使用 `pnpm`，除非有明确理由切换包管理器。

```bash
pnpm install
pnpm run dev
pnpm run build
pnpm run build:normal
pnpm run lint:eslint
```

重要脚本说明：

- `pnpm run dev`：使用 `config/vite.config.dev.ts` 启动 Vite 开发服务。
- `pnpm run build`：先执行 `vue-tsc --noEmit --skipLibCheck`，再执行优化版 Vite 构建。
- `pnpm run build:normal`：使用生产配置执行普通 Vite 构建。
- `pnpm run lint:eslint`：修复 `src` 和 `mock` 下的 ESLint 问题。

## 运行时与代理

`src/main.ts` 会初始化来自 `@sparkzxl/ui-components` 的 `requestSecure`。

开发环境：

- `.env.development` 设置 `VITE_APP_BASE_API=/api`。
- `config/vite.config.dev.ts` 将 `/api` 代理到 `http://127.0.0.1:8090`，并移除 `/api` 前缀。

生产环境：

- Docker 将前端构建为 `dist` 静态资源。
- Nginx 托管前端页面，并通过 `default.conf.template` 代理 `/api`。

## 目录结构

```text
src/main.ts                         应用启动入口
src/router                          Vue Router 配置和路由模块
src/store                           Pinia 状态管理
src/layout                          后台布局壳
src/views                           业务页面
src/api                             后端资源接口封装
src/pageconfig                      QueryForm 和 PTable 的 JSON 配置
src/components                      项目组件和全局组件注册
src/hooks                           项目内组合式函数和工具
src/types                           项目类型和共享类型导出
src/locale                          国际化文本，包括菜单文案
config                              Vite 配置和插件
docs                                项目开发文档
```

## 标准业务模块模式

大多数管理页面遵循下面的四件套结构：

```text
src/api/example.ts
src/pageconfig/example.json
src/router/modules/example.ts
src/views/example-management/example-list/index.vue
```

职责划分：

- `api/*.ts`：封装后端接口，建议补充 TypeScript 类型。
- `pageconfig/*.json`：描述查询表单字段、表格列、顶部按钮和行操作按钮。
- `views/**/index.vue`：维护页面状态、分页、loading、弹窗显隐和事件映射。
- `router/modules/*.ts`：注册路由和菜单。

新增标准管理页面时，建议按下面顺序处理：

1. 在 `src/api` 新增资源 API 文件。
2. 在 `src/pageconfig` 新增页面 JSON 配置。
3. 在 `src/views` 新增页面目录和页面组件。
4. 在 `src/router/modules` 新增或更新路由模块。
5. 如果是新的一级路由组，更新 `src/router/modules/index.ts`。
6. 在 `src/locale/zh-CN/router.ts` 和 `src/locale/en-US/router.ts` 补充菜单文案。
7. 条件允许时运行 `pnpm run build`。

## 组件与页面配置

项目在 `src/components/index.ts` 中全局注册共享组件。

常用组件：

- `QueryForm`：根据 `FormRecord` 渲染查询表单。
- `PTable`：根据 `TableRecord` 渲染表格。
- `EditForm`：根据 `FormRecord` 渲染编辑表单。
- `EditModal`：包裹 `EditForm` 的弹窗组件。
- `SelectDS`：支持本地数据源和 HTTP 数据源的选择器。
- `Breadcrumb`、`SvgIcon`、`Chart`、`AceEditor`、上传组件等。

本项目推荐的列表页写法：

```vue
<QueryForm v-model="queryParam" :config="queryFormConfig" @event="handleEvent" />
<PTable
  :data="tableData"
  :loading="loading"
  pagination
  :total="pageTotal"
  :config="tableConfig"
  :page-param="pageParam"
  @update:page="updatePageParam"
  @event="handleEvent"
/>
```

使用 `useEventHandle` 将 JSON 配置里的 `method` 映射为页面方法：

```ts
const handleEvent = useEventHandle({
  add: addData,
  edit: editData,
  delete: deleteData,
  search,
});
```

JSON 按钮配置里的 `method` 必须能在事件映射中找到同名 key。

## API 封装规则

优先编写带类型的 API 封装：

```ts
import { requestSecure } from '@sparkzxl/ui-components';
import { PageParam, PageRecord } from '@/types/global';

export function page(pageParam: PageParam, queryParam: ExampleQuery) {
  return requestSecure.post<PageRecord<ExampleVO>>({
    url: '/admin/example/page',
    params: pageParam,
    data: queryParam,
  });
}
```

`requestSecure` 成功时会直接返回后端响应中的 `result`，不要把成功响应当成 `AxiosResponse`。

正确写法：

```ts
const pageData = await page(pageParam.value, queryParam.value);
tableData.value = pageData.records;
```

不要写成：

```ts
const response = await page(pageParam.value, queryParam.value);
tableData.value = response.data.records;
```

## 数据源规则

构造可复用字段数据源时，优先使用 `src/utils/DataSourceManager.ts` 和 `src/hooks/dataSourceFactory.ts`。

本地数据源：

```ts
dataSourceManager.createStaticSource([
  { label: '启用', value: true },
  { label: '禁用', value: false },
]);
```

HTTP 数据源：

```ts
dataSourceManager.createHttpSource(
  {
    url: '/admin/application/list',
    method: 'post',
    parameter: JSON.stringify({ status: true }),
  },
  {
    convert: '{"key":"id","label":"appName","value":"appId"}',
  },
);
```

`SelectDS` 会把选项值标准化为字符串。如果后端需要布尔值或数字，提交前需要在业务层转换。

## 编辑准则

- 改动范围尽量收敛到当前需求涉及的模块。
- 不要重写无关格式。
- 不要删除现有生成的 `.js` 或 `.js.map` 文件，除非用户明确要求。
- 工作区可能已有用户改动。不要回滚、覆盖或清理不是自己产生的改动。
- 优先沿用已有模式，不要轻易引入新抽象。
- 新增 API 文件时尽量补充 TypeScript 类型。
- 保持页面 JSON 中的 `method` 与页面事件处理函数一致。
- 保持路由 `meta.locale` 与 `src/locale` 中的菜单文案一致。

## 已知架构注意点

- `src/router/index.ts` 负责 token 检查、用户信息加载、路由权限判断和登录重定向。
- `src/store/modules/user/index.ts` 通过 `@sparkzxl/ui-components` 管理 token、登录/退出和用户信息持久化。
- `src/hooks/permission.ts` 当前角色判断偏宽松，因为 `filter()` 返回空数组时仍为 truthy。如果要实现严格 RBAC，需要优先修正这里。
- `src/mock/index.ts` 引用了模板 mock 模块；mock 不是当前核心业务链路的一部分。
- `src` 中同时存在 `.ts`、`.js` 和 `.js.map` 文件。处理时要谨慎，避免无关清理。

## 验证建议

代码改动优先运行：

```bash
pnpm run build
```

如果只是文档改动，至少确认文件存在、标题结构可读、引用路径有效。若文档中的示例面向复制粘贴使用，应对照项目现有写法检查字段名、事件名和类型是否一致。

## 相关文档

- `docs/ui-components-usage.md`：本项目中共享组件和共享类型的详细用法。
- `README.md`：上游模板和项目基础介绍。
- `MIGRATION_GUIDE.md`：迁移说明。
