# 映射模式与规则插件化实施计划

> 类型：实施计划 · 状态：进行中 · 真相源：代码（冲突时以代码为准）
>
> 关联文档：
> - [`../contract/mapping-field-save-contract.md`](../contract/mapping-field-save-contract.md)
> - [`../archive/plans/2026-06-09-mapping-plan-extension.md`](../archive/plans/2026-06-09-mapping-plan-extension.md)

## 背景

字段映射扩展后，系统中同时存在两类变化点：

1. 映射模式变化点：围绕 `MappingModeEnum` 的 `SOURCE_VALUE`、`STATIC_VALUE`、`VALUE_MAPPING`、`ADVANCED` 取值模式，不同模式决定字段保存时清理哪些配置、执行时启用哪些规则能力。
2. 映射规则变化点：围绕 `MappingRuleType` 的 `DEFAULT`、`CONDITION`、`COMPOSE`、`TYPE_CONVERSION` 规则骨架，每类规则需要声明前端骨架、参数规格、模板参数解析状态、规则配置解析与模板合并逻辑。

原先 `MappingRuleSkeletonProvider` 聚集了大量静态常量和判断逻辑，容易把“规则骨架定义”和“模式执行行为”混在一起。后续新增规则或新增映射模式时，需要先明确扩展点归属，避免继续堆叠中心类。

## 结论

可行，并且应该围绕 `MappingModeEnum` 做第一层分类：

- `MappingModeEnum` 表达字段映射取值模式，是保存、编译、执行能力矩阵的主轴。
- `MappingModePlugin` 表达某个模式的行为插件，负责该模式下的字段配置清理、初始值计算、规则启用判断。
- `MappingRuleSkeletonPlugin` 表达某个规则类型的骨架插件，负责规则属性定义、参数规格、模板参数是否已解析、规则配置解析与模板合并。
- `MappingRuleSkeletonProvider` 保留为聚合门面，向外提供统一 API；它不再直接维护各规则的静态属性定义，但可以维护跨规则聚合入口，例如 `isTemplateParamResolved(name, ruleConfig)`。

`isTemplateParamResolved` 的边界：

- 对外入口放在 `MappingRuleSkeletonProvider`，因为模板参数解析器只应依赖一个规则骨架聚合服务。
- 具体参数是否解析完成由对应 `MappingRuleSkeletonPlugin` 判断，因为不同规则的参数落在不同配置对象里，例如默认值规则、条件规则、组合规则、类型转换规则。
- 插件注册表 `MappingRuleSkeletonPluginRegistry` 负责按 `supportsTemplateParam(name)` 路由到具体插件。

## 目标结构

```text
mapping/
  MappingModeEnum.java
  MappingModeCapability.java
  MappingRuleSkeletonProvider.java
  plugin/
    condition/
      MappingConditionPlugin.java
      MappingConditionPluginRegistry.java
      DefaultMappingConditionPlugin.java
    defaultvalue/
      DefaultValuePlugin.java
      DefaultValuePluginRegistry.java
      StaticDefaultValuePlugin.java
      ConfigDefaultValuePlugin.java
      SafeExpressionDefaultValuePlugin.java
    compose/
      ValueComposerPlugin.java
      ValueComposerResolver.java
      ValueComposerPluginRegistry.java
      TemplateValueComposerPlugin.java
    typeconversion/
      TypeConversionPlugin.java
      TypeConversionPluginRegistry.java
      AbstractTypeConversionPlugin.java
      DateFormatTypeConversionPlugin.java
      DecimalScaleTypeConversionPlugin.java
      BooleanNormalizeTypeConversionPlugin.java
      NumberNormalizeTypeConversionPlugin.java
  mode/
    MappingModePlugin.java
    MappingModePluginRegistry.java
    SourceValueMappingModePlugin.java
    StaticValueMappingModePlugin.java
    ValueMappingModePlugin.java
    AdvancedMappingModePlugin.java
  skeleton/
    MappingRuleSkeletonPlugin.java
    MappingRuleSkeletonPluginRegistry.java
    DefaultRuleSkeletonPlugin.java
    ConditionRuleSkeletonPlugin.java
    ComposeRuleSkeletonPlugin.java
    TypeConversionRuleSkeletonPlugin.java
```

## 职责划分

### `MappingModeEnum`

`MappingModeEnum` 是模式分类入口，负责声明稳定的模式编码、文案和能力矩阵。

每个模式至少回答：

- 是否读取源字段值
- 是否读取固定值
- 是否启用值映射表
- 是否支持默认值规则
- 是否支持条件规则
- 是否支持组合规则
- 是否支持类型转换规则

### `MappingModePlugin`

`MappingModePlugin` 是执行行为扩展点，按 `MappingModeEnum` 一对一实现。

它负责：

- 保存字段映射时按模式清理无效配置
- 执行字段映射时计算初始值
- 判断当前模式是否执行条件、值映射、默认值、组合、类型转换
- 判断默认值规则类型是否被当前模式接受

新增映射模式时，应新增：

- `MappingModeEnum` 枚举值与能力矩阵
- 对应 `MappingModePlugin` 实现
- 注册表与测试覆盖

### `MappingRuleSkeletonPlugin`

`MappingRuleSkeletonPlugin` 是规则骨架扩展点，按 `MappingRuleType` 一对一实现。

它负责：

- 声明前端规则骨架
- 声明 `RuleConfigSpec`
- 声明模板参数 `ParamSpec`
- 判断模板参数是否已被绑定配置解析
- 从 JSON 解析规则配置到 `MappingRuleConfig`
- 判断、合并、模板绑定某一类规则配置

新增规则类型时，应新增：

- `MappingRuleType` 枚举值
- 对应规则配置模型
- 对应 `MappingRuleSkeletonPlugin`
- 执行期插件或执行器逻辑
- 前端规则展示与表单适配
- 规则解析、模板参数、执行行为测试

### `MappingRuleSkeletonProvider`

`MappingRuleSkeletonProvider` 是兼容外部调用的聚合门面。

它负责：

- 聚合所有规则骨架列表
- 聚合参数规格与规则配置规格
- 对外提供 `isTemplateParamResolved`
- 对外提供规则配置解析、合并、模板绑定入口
- 隔离调用方对具体插件注册表的依赖

它不应重新持有某个具体规则的字段常量、静态骨架列表或规则特定解析逻辑。

## 规则字段契约收紧

状态：已实施。

原 `MappingRuleSkeletonFieldNames` 同时承载了两类内容：

1. 规则配置模型的稳定 JSON 字段名，例如 `MappingConditionRule.leftPath`、`operator`、`rightValue`。
2. 规则骨架或模板绑定使用的参数名，例如 `sourceFieldPath`、`sourceFieldPaths`。

这会导致新增规则时需要同时修改规则类、规则骨架插件和中心字段常量类。更理想的边界是：稳定字段名跟随规则类，不稳定展示定义留在规则骨架插件。

### 不可变字段名跟随规则类

规则类的 JSON 字段名属于稳定契约，应在对应规则类旁边定义，避免骨架层重新声明一份。

已落地形态：

```java
public class MappingConditionRule {

    public static final class Fields {
        public static final String LEFT_PATH = "leftPath";
        public static final String OPERATOR = "operator";
        public static final String RIGHT_VALUE = "rightValue";

        private Fields() {
        }
    }
}
```

规则骨架插件引用规则类字段常量：

```java
new MappingRuleSkeletonVO()
        .setTypeField(MappingConditionRule.Fields.OPERATOR);

putRuleSpec(specs, ruleType().name(), MappingConditionOperator.EQ.name(),
        List.of(
                MappingConditionRule.Fields.LEFT_PATH,
                MappingConditionRule.Fields.OPERATOR,
                MappingConditionRule.Fields.RIGHT_VALUE),
        List.of(
                MappingConditionRule.Fields.LEFT_PATH,
                MappingConditionRule.Fields.OPERATOR,
                MappingConditionRule.Fields.RIGHT_VALUE));
```

已归位：

- `DefaultValueRule.Fields.TYPE / VALUE / KEY / EXPRESSION`
- `ComposeRule.Fields.TYPE / SOURCE_FIELD_PATHS / SEPARATOR / TEMPLATE`
- `TypeConversionRule.Fields.TYPE / SOURCE_PATTERN / TARGET_PATTERN / SCALE / ROUNDING_MODE / TRUE_VALUES / FALSE_VALUES / NUMBER_TYPE`

### 可变骨架定义留在插件

以下内容仍由各 `MappingRuleSkeletonPlugin` 自己维护：

- 字段 label、help、placeholder 文案
- 字段组件类型，例如 `INPUT`、`SELECT`、`TAGS`、`TEXTAREA`
- subtype 描述与展示顺序
- 下拉选项
- 某个 subtype 的 allowed/required 字段组合
- 模板参数默认生成规则
- 模板参数是否已解析的规则特定判断

这样新增或调整骨架展示时，只改对应插件，不影响规则模型契约。

### 模板绑定参数单独归类

`sourceFieldPath`、`sourceFieldPaths` 这类名称不是某个规则类字段本身，而是模板绑定语义。它们不应和规则模型字段混在 `MappingRuleSkeletonFieldNames` 中。

已拆出：

```java
public final class RuleTemplateBindingParams {
    public static final String SOURCE_FIELD_PATH = "sourceFieldPath";
    public static final String SOURCE_FIELD_PATHS = "sourceFieldPaths";

    public static String placeholder(String name) {
        return "${" + name + "}";
    }
}
```

迁移后已确认生产代码无外部依赖，`MappingRuleSkeletonFieldName` 与 `MappingRuleSkeletonFieldNames` 兼容入口均已删除。后续应直接引用规则类 `Fields` 或 `RuleTemplateBindingParams`。

### 规则类字段契约校验作为第二阶段

已落地规则类字段契约校验，骨架插件显式声明自己对应的规则配置模型：

```java
public interface MappingRuleSkeletonPlugin<T> {
    MappingRuleType ruleType();

    Class<T> ruleClass();
}
```

当前对应关系：

- `DEFAULT` -> `DefaultValueRule`
- `CONDITION` -> `MappingConditionRule`
- `COMPOSE` -> `ComposeRule`
- `TYPE_CONVERSION` -> `TypeConversionRule`

注册表已校验每个 `MappingRuleType` 有且仅有一个骨架插件，并且不能有多个骨架插件绑定同一个规则类。这样新增规则时，`MappingRuleType`、规则配置模型、骨架插件三者的关系会被测试和启动校验共同约束。

`ruleClass()` 不只是绑定声明，还用于注册表启动校验：

1. 规则类必须有 `Fields` 内部类。
2. `Fields` 中声明的字符串常量必须和规则类真实实例属性一一对应。
3. `skeleton().typeField`、子类型字段、`RuleConfigSpec.allowedFields/requiredFields` 中声明的规则字段必须来自该规则类 `Fields`。
4. `sourceFieldPath`、`sourceFieldPaths` 这类模板绑定参数允许作为骨架字段出现，但不要求存在于规则类属性中。

已把接口泛型化为 `MappingRuleSkeletonPlugin<T>`。泛型表达“插件对应哪个规则类”，`ruleClass()` 继续作为运行时契约校验入口；字段名约束仍由 `ruleClass()` + `Fields` 反射校验承担。

已补充轻量级 `RuleConfigSpec` 生成收紧：各骨架插件的 `allowedFields` 从当前 subtype 的 `skeleton().typeField` 与前端可见字段自动推导，`requiredFields` 仍由插件显式声明。这样新增 subtype 时只需要维护骨架字段和必填语义，避免 `allowedFields` 与骨架展示字段手写两份后脱节。

因此推荐顺序：

1. 字段名常量已归位到规则类。
2. 规则类字段契约校验已通过 `ruleClass()` + `Fields` 落地。
3. `MappingRuleSkeletonPlugin<T>` 泛型化已落地，插件与规则配置模型绑定更明确。
4. `RuleConfigSpec.allowedFields` 已由骨架字段推导，`requiredFields` 保持显式声明。
5. 暂不引入注解或字段描述符生成完整 `RuleConfigSpec`；必填语义和 subtype 差异仍由插件维护，避免把展示协议、规则模型和校验策略过度耦合。

## 实施步骤

### 阶段一：骨架属性插件化

状态：已基本落地。

- 将 `DEFAULT`、`CONDITION`、`COMPOSE`、`TYPE_CONVERSION` 的骨架定义迁入 `skeleton/*RuleSkeletonPlugin`。
- 将参数规格、规则配置规格、默认模板参数名迁入对应插件。
- 将 `isTemplateParamResolved` 的规则特定判断迁入对应插件。
- `MappingRuleSkeletonProvider` 保留外部入口并委托 `MappingRuleSkeletonPluginRegistry`。

验收点：

- `MappingRuleSkeletonProvider` 不再直接维护各规则静态骨架常量。
- 模板参数解析器只依赖 `MappingRuleSkeletonProvider`。
- 每个规则插件有独立单测覆盖参数规格、默认参数名、解析状态判断。

### 阶段二：模式行为插件化

状态：已基本落地。

- 以 `MappingModeEnum` + `MappingModeCapability` 表达模式能力矩阵。
- 以 `mode/*MappingModePlugin` 承载保存清理与执行行为判断。
- `MappingModePluginRegistry` 按 `MappingModeEnum` 路由插件。
- `MappingPlanCompiler`、`MappingPluginPipeline`、字段保存链路通过模式插件判断行为。

验收点：

- 新增模式时不需要修改执行流水线的大段 `switch` 或 `if`。
- 保存字段映射时，不同模式的无效配置由对应模式插件清理。
- 执行字段映射时，默认值、条件、组合、类型转换由模式能力矩阵控制。

### 阶段三：运行时规则插件分类收紧

状态：已实施。

执行期规则插件已从 `mapping/` 根包迁入 `mapping/plugin/*` 分类目录：

```text
mapping/plugin/
  condition/       条件判断插件与注册表
  defaultvalue/    默认值提供插件与注册表
  compose/         多源字段合成插件与注册表
  typeconversion/  类型转换插件与注册表
```

当前分类：

- `condition`：`MappingConditionPluginRegistry`、`MappingConditionPlugin`、`DefaultMappingConditionPlugin`
- `defaultvalue`：`DefaultValuePluginRegistry`、`DefaultValuePlugin`、`StaticDefaultValuePlugin`、`ConfigDefaultValuePlugin`、`SafeExpressionDefaultValuePlugin`
- `compose`：`ValueComposerPluginRegistry`、`ValueComposerPlugin`、`ValueComposerResolver`、`TemplateValueComposerPlugin`
- `typeconversion`：`TypeConversionPluginRegistry`、`TypeConversionPlugin`、`AbstractTypeConversionPlugin`、各类型转换实现

约束：

1. `mapping/plugin/*` 只承载运行时规则行为插件，不承载模式行为插件和规则骨架插件。
2. `mapping/mode/*` 继续围绕 `MappingModeEnum` 承载模式行为。
3. `mapping/skeleton/*` 继续围绕 `MappingRuleType` 承载规则骨架与模板参数定义。
4. 运行时插件使用显式 import 依赖规则模型，避免通过 `mapping.*` 通配导入扩大根包耦合。
5. `MappingPluginPipeline` 只编排执行顺序，不直接遍历插件集合；具体插件选择由各分类 `*PluginRegistry` 负责。
6. 结构测试固定插件包名与 Spring Component 扫描，防止后续插件重新回流到根包。

运行时规则插件命名规范：

1. `mapping/plugin/*` 下的扩展点接口统一以 `Plugin` 结尾，强调它们是可插拔执行行为，而不是普通领域服务。
2. 类名格式为 `<RuleBehavior><Plugin>` 或 `<Subtype><RuleBehavior><Plugin>`，其中 `RuleBehavior` 对应运行时规则行为，例如 `MappingCondition`、`DefaultValue`、`ValueComposer`、`TypeConversion`。
3. 具体执行动作放在方法名中表达，例如 `shouldMap`、`provide`、`compose`、`convert`，类名不再用 `Evaluator`、`Provider`、`Composer`、`Converter` 混合作为扩展点后缀。
4. `Default` 只表示内置默认实现，不表示默认值规则；默认值规则实现应使用 `StaticDefaultValuePlugin`、`ConfigDefaultValuePlugin`、`SafeExpressionDefaultValuePlugin` 这类 subtype 前缀。

当前命名：

- `MappingConditionPluginRegistry` 查找 `MappingConditionPlugin`，实现类 `DefaultMappingConditionPlugin`。
- `DefaultValuePluginRegistry` 查找 `DefaultValuePlugin`，实现类 `StaticDefaultValuePlugin`、`ConfigDefaultValuePlugin`、`SafeExpressionDefaultValuePlugin`。
- `ValueComposerPluginRegistry` 查找 `ValueComposerPlugin`，实现类 `TemplateValueComposerPlugin`。
- `TypeConversionPluginRegistry` 查找 `TypeConversionPlugin`，`AbstractTypeConversionPlugin` 和各类型转换实现继续沿用 `<Subtype>TypeConversionPlugin`。

### 阶段四：新增规则骨架开发流程固化

状态：已实施。

新增规则时按以下流程：

1. 定义规则类型与配置模型，并在规则类内声明稳定字段名常量。
2. 实现对应 `MappingRuleSkeletonPlugin`，引用规则类字段常量声明骨架、参数、解析、合并和模板绑定。
3. 仅在该插件内维护展示文案、组件类型、下拉选项、required/allowed 字段组合等可变骨架定义。
4. 如规则影响执行行为，实现执行期插件或接入执行流水线。
5. 在 `MappingModeCapability` 中明确哪些模式支持该规则。
6. 在前端规则管理页面读取后端骨架渲染，不硬编码新规则字段。
7. 增加后端单测与必要的前端适配测试。

最小改动目标：

- 新增普通规则骨架时，不修改 `MappingRuleSkeletonProvider`。
- 新增普通规则骨架时，不修改中心字段名常量类。
- 新增模式支持关系时，只修改 `MappingModeEnum` / `MappingModeCapability` 与对应模式插件。
- 新增执行行为时，只新增或接入对应执行期插件。

已落地护栏：

1. `MappingRuleSkeletonPluginRegistry` 构造时校验所有 `MappingRuleType` 都有且仅有一个 `MappingRuleSkeletonPlugin` 覆盖。
2. `MappingRuleSkeletonPluginRegistry` 构造时校验不同骨架插件不能绑定同一个规则配置模型。
3. `MappingRuleSkeletonPluginRegistry` 构造时校验规则类 `Fields` 与真实属性一致。
4. `MappingRuleSkeletonPluginRegistry` 构造时校验骨架字段和规则配置规格不能声明规则类 `Fields` 之外的字段。
5. `MappingPluginStructureTest` 固定 `MappingRuleSkeletonProvider` 只能作为规则无关门面，不能重新写入具体规则类型、规则字段常量或骨架 VO 定义。
6. `MappingPluginStructureTest` 固定稳定字段名继续跟随规则模型的 `Fields` 内部类。
7. `MappingRuleSkeletonPluginRegistryTest` 覆盖缺失规则骨架插件、重复规则骨架插件、重复规则类绑定、规则类字段契约不一致、骨架字段越界的失败场景。
8. `MappingRuleSkeletonPluginRegistryTest` 校验每个规则骨架 subtype 必须与后端枚举值一致，并且每个 subtype 都必须存在匹配的 `RuleConfigSpec`。
9. `MappingRuleSkeletonPluginRegistryTest` 校验 `RuleConfigSpec.allowedFields/requiredFields` 必须与骨架字段和规则类 `Fields` 对齐，禁止出现前端可见但后端解析规格缺失的字段。
10. `MappingRuleSkeletonPluginRegistryTest` 校验 `SELECT` 字段选项必须来自后端枚举，禁止骨架插件手写一份与枚举脱节的下拉数据源。

本轮通过上述护栏发现 `TypeConversionType.STRING_LOWER_CASE` 只存在枚举值，缺少骨架、解析规格和运行时插件。已补齐：

- `TypeConversionRuleSkeletonPlugin` 暴露 `STRING_LOWER_CASE` subtype，并声明对应 `RuleConfigSpec`。
- 新增 `StringLowerCaseTypeConversionPlugin`，并注册进 `TypeConversionPluginRegistry` 默认内置插件集合。
- `MappingPluginPipelineTest` 使用真实内置插件覆盖 `STRING_LOWER_CASE` 默认注册与执行链路。
- `MappingPluginStructureTest` 固定新增插件的包名、命名和 Spring Component 结构。

### 阶段五：映射框架代码文档规范化

状态：已实施。

已对 `org.apollo.data.gateway.infrastructure.framework.mapping` 包下顶层类、接口、枚举、record 补充类注释，并按项目格式统一元信息：

```java
/**
 * <p>
 * 类职责说明。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
```

注释范围：

- 根包映射计划、执行上下文、规则模型、配置解析、骨架门面等类。
- `mapping/mode/*` 模式行为插件与注册表。
- `mapping/plugin/*` 运行时规则行为插件、注册表和解析器。
- `mapping/skeleton/*` 规则骨架插件、注册表和模板绑定上下文。

约束：

1. 类职责说明统一放在 `<p>...</p>` 中。
2. `@author`、`@since`、`@version` 顺序保持一致。
3. record 的 `@param` 说明保留在元信息之后。
4. 方法注释重点描述扩展点、契约、参数语义和异常条件，避免给简单 getter/setter 增加无效注释。

已验证 mapping 包下 Java 文件均包含统一的 `@since 2026-06-14 11:08:15` 与 `@version 1.0`。

## 风险与约束

- `MappingModeEnum` 是保存和执行的主轴，能力矩阵调整会改变线上映射行为，必须有回归测试。
- `MappingRuleSkeletonPlugin` 负责前端骨架协议，字段名变更会影响模板和前端渲染，必须保持兼容或提供迁移。
- `isTemplateParamResolved` 不能只放在模板解析器里，否则新增规则时会出现解析器感知所有规则结构的问题。
- 执行插件目录迁移会引入较多 package/import 变更，应独立提交，避免和行为修改混在一起。
- 规则类字段常量迁移时，必须保证 JSON 字段名不变；这是代码收紧，不是协议变更。
- `MappingRuleSkeletonFieldName` 与 `MappingRuleSkeletonFieldNames` 兼容入口已删除，后续如果需要新增跨规则字段聚合能力，应先评估是否属于新协议，而不是恢复中心字段常量类。

## 前端适配实施

状态：已实施。

本轮已把字段映射编辑页对 `MappingModeEnum` 的能力判断接入后端协议：

1. 后端新增 `GET /admin/mapping-rule-template/mode/list`，返回模式编码、展示名称、能力矩阵和支持的 `MappingRuleType` 列表。
2. 前端 `mapping-rule-template` API 新增 `MappingModeVO`、`MappingModeCapabilityVO` 和 `listMappingModes`。
3. 前端 `fieldMappingUtils` 提供 `setMappingModeOptionsFromServer`、`supportsDefaultRule`、`supportsConditionRule`、`supportsComposeRule`、`supportsTypeConversionRule` 等统一判断入口。
4. `FieldMappingConfig` 初始化时加载后端模式列表；生产链路不存在离线场景，接口失败时显式报错并禁用新增/编辑字段映射，不再静默回退到本地四种模式配置。
5. `FieldMappingEditModal` 的模式选项、规则链路展示、规则表单展示、参数校验、提交清理均改为基于能力矩阵判断，不再直接按 `SOURCE_VALUE`、`STATIC_VALUE`、`VALUE_MAPPING`、`ADVANCED` 分支决定规则能力。

新增模式或调整能力时，应以后端 `MappingModeEnum` 能力矩阵为准；前端不再以“离线可用”为目标维护静默兜底协议。
本轮已删除前端 `FALLBACK_MAPPING_MODE_OPTIONS` / `FALLBACK_MAPPING_MODE_CAPABILITIES`，未知模式能力按全 false 处理，并在任务提交前校验映射模式必须来自已加载的后端模式列表。

## 当前建议

短期以当前实现为基线：

- 保留 `MappingRuleSkeletonProvider` 作为统一入口。
- 保留 `skeleton` 目录承载规则骨架插件。
- 保留 `mode` 目录承载模式行为插件。
- 保留 `plugin` 目录承载运行时规则行为插件，并按 `condition/defaultvalue/compose/typeconversion` 分类。
- 后续新增普通规则骨架时，按阶段四流程新增规则模型、骨架插件、能力矩阵与执行插件；如果需要修改 `MappingRuleSkeletonProvider` 或恢复中心字段名类，应先确认是不是新增了跨规则聚合能力或兼容协议迁移，而不是普通规则扩展。

## 验证记录

已完成聚焦验证：

```bash
mvn test -pl data-gateway-server -am -Dtest=MappingRuleSkeletonPluginRegistryTest,MappingPluginStructureTest -Dsurefire.failIfNoSpecifiedTests=false
```

结果：

- `MappingRuleSkeletonPluginRegistryTest`：17 个测试通过。
- `MappingPluginStructureTest`：11 个测试通过。
- 合计：28 个测试通过，0 失败，0 错误。

已完成完整 mapping 回归：

```bash
mvn test -pl data-gateway-server -am -Dtest=MappingPluginStructureTest,MappingRuntimeRulePluginRegistryTest,MappingRuleBindingSlotTest,MappingRuleConfigParserTest,MappingRuleSkeletonProviderTest,MappingRuleSkeletonPluginRegistryTest,MappingRuleTemplateServiceImplTest,MappingRuleServiceImplTest,TransformTaskServiceImplFieldMappingTest,MappingRuleTemplateStructureTest,MappingModeEnumTest,MappingModePluginRegistryTest,MappingPluginPipelineTest,MappingPlanCompilerTest,MappingPlanExecutorTest,DataTransformFieldMappingExecutorTest -Dsurefire.failIfNoSpecifiedTests=false
```

结果：203 个测试通过，0 失败，0 错误。

本轮字段映射前端适配已完成聚焦验证：

```bash
mvn test -pl data-gateway-server -am -Dtest=MappingRuleTemplateServiceImplTest,MappingRuleTemplateStructureTest,MappingModeEnumTest -Dsurefire.failIfNoSpecifiedTests=false
npx vue-tsc --noEmit --skipLibCheck
npm run build
```

结果：

- 后端聚焦测试：20 个测试通过，0 失败，0 错误。
- 前端类型检查通过。
- 前端生产构建通过。

已完成 apiFilter 数据映射链路聚焦验证：

```bash
mvn test -pl data-gateway-server -am -Dtest=RpcRequestDataSchemaMappingApiFilterTest,TransformTaskInstanceRpcResponseDataFilterTest,TransformTaskInstanceRpcResponseHandleApiFilterTest,DefaultApiFilterChainTest,DataTransformFieldMappingExecutorTest,DataTransformPassThroughExecutorRequestBodyTest,MappingPlanCompilerTest,MappingPlanExecutorTest,MappingPluginPipelineTest,MappingResolverCompatibilityTest -Dsurefire.failIfNoSpecifiedTests=false
```

覆盖范围：

- `RequestDataSchemaMappingApiFilter` 将解密请求体标准化为 schema body。
- `TransformTaskInstanceCreateApiFilter` 通过 `DataTransformFieldMappingExecutor` 构建目标 RPC 请求体。
- `DataTransformFieldMappingExecutor` 覆盖请求映射、响应映射、数组响应、值映射、默认值规则和映射计划缓存。
- `TransformTaskInstanceRpcResponseDataFilter` 校验 RPC 批量响应并写入响应数据上下文。
- `TransformTaskInstanceRpcResponseHandleApiFilter` 覆盖按 taskId 匹配响应、`responseTransform=true` 时调用响应映射执行器并返回转换结果。
- `DefaultApiFilterChainTest` 固定过滤器顺序，确保属性生产者先于消费者执行。

结果：106 个测试通过，0 失败，0 错误。

已完成 mapping 与 apiFilter 合并回归：

```bash
mvn test -pl data-gateway-server -am -Dtest=MappingPluginStructureTest,MappingRuntimeRulePluginRegistryTest,MappingRuleBindingSlotTest,MappingRuleConfigParserTest,MappingRuleSkeletonProviderTest,MappingRuleSkeletonPluginRegistryTest,MappingRuleTemplateServiceImplTest,MappingRuleServiceImplTest,TransformTaskServiceImplFieldMappingTest,MappingRuleTemplateStructureTest,MappingModeEnumTest,MappingModePluginRegistryTest,MappingPluginPipelineTest,MappingPlanCompilerTest,MappingPlanExecutorTest,DataTransformFieldMappingExecutorTest,RpcRequestDataSchemaMappingApiFilterTest,TransformTaskInstanceRpcResponseDataFilterTest,TransformTaskInstanceRpcResponseHandleApiFilterTest,DefaultApiFilterChainTest,DataTransformPassThroughExecutorRequestBodyTest,MappingResolverCompatibilityTest -Dsurefire.failIfNoSpecifiedTests=false
```

结果：229 个测试通过，0 失败，0 错误。

本轮补齐 `STRING_LOWER_CASE` 后已重新完成 mapping 与 apiFilter 合并回归：

```bash
mvn test -pl data-gateway-server -am -Dtest=MappingPluginStructureTest,MappingRuntimeRulePluginRegistryTest,MappingRuleBindingSlotTest,MappingRuleConfigParserTest,MappingRuleSkeletonProviderTest,MappingRuleSkeletonPluginRegistryTest,MappingRuleTemplateServiceImplTest,MappingRuleServiceImplTest,TransformTaskServiceImplFieldMappingTest,MappingRuleTemplateStructureTest,MappingModeEnumTest,MappingModePluginRegistryTest,MappingPluginPipelineTest,MappingPlanCompilerTest,MappingPlanExecutorTest,DataTransformFieldMappingExecutorTest,RpcRequestDataSchemaMappingApiFilterTest,TransformTaskInstanceRpcResponseDataFilterTest,TransformTaskInstanceRpcResponseHandleApiFilterTest,DefaultApiFilterChainTest,DataTransformPassThroughExecutorRequestBodyTest,MappingResolverCompatibilityTest -Dsurefire.failIfNoSpecifiedTests=false
```

结果：235 个测试通过，0 失败，0 错误。

已完成前端规则页静态巡检：

```bash
rg -n "system-management/mapping-rule|mappingMode ===|mappingMode !==|MappingRuleSkeletonFieldName|MappingRuleSkeletonFieldNames|DEFAULT_STATIC_VALUE|MAPPING_MODE_OPTIONS|supportsDefaultRule|supportsTypeConversion|supportsConditionRule|supportsComposeRule|supportsStaticValue|supportsValueMapping" data-gateway-web/src -g '!**/node_modules/**'
```

结论：

- 活跃源码没有继续引用旧的 `system-management/mapping-rule-management`、`system-management/mapping-rule-template-management` 路由。
- 活跃源码没有继续使用 `mappingMode === ...` 或 `mappingMode !== ...` 直接分支决定规则能力。
- `SOURCE_VALUE`、`STATIC_VALUE`、`VALUE_MAPPING`、`ADVANCED` 不再作为前端能力判断分支；仅允许出现在默认新建值、展示字面量或后端协议值处理处，运行时展示、校验和提交清理由后端模式能力矩阵驱动。
- `DEFAULT_STATIC_VALUE` 等命中属于规则管理页内置模板示例数据，不属于 MappingMode 能力判断。
- 前端操作文档中的规则管理示例路径已从 `system-management` 更新为 `rule-management`。
- `system-management` 路由当前仅保留字典和缓存管理；迁移后无路由引用的旧 `src/views/system-management/value-mapping-management/index.vue` 已移除，值映射统一保留在 `src/views/rule-management/value-mapping-management/index.vue`。
- 本地 ignored 的旧 `src/router/modules/system-management.js`、`src/router/modules/system-management.js.map`、`src/locale/zh-CN/router.js`、`src/locale/zh-CN/router.js.map` 已清理，避免无后缀 import 优先解析到旧 JS 产物。

前端规则页巡检后补充验证：

```bash
npx vue-tsc --noEmit --skipLibCheck
npm run build
```

结果：

- 前端类型检查通过。
- 前端生产构建通过。

已增加前端 MappingMode 静态保护：

- 新增 `data-gateway-web/scripts/check-mapping-mode-guard.mjs`，扫描 `src` 下 `.ts`、`.js`、`.vue`、`.json`、`.map` 文件。
- 新增 `npm run check:mapping-mode`。
- 保护范围：
  - 禁止活跃源码直接使用 `mappingMode === 'SOURCE_VALUE'`、`mappingMode !== 'ADVANCED'` 等模式比较决定能力。
  - 禁止恢复 `system-management/mapping-rule-management`、`system-management/mapping-rule-template-management`、`system-management/value-mapping-management` 旧路径。
  - 禁止恢复 `menu.system_management.value_mapping_manage` 旧菜单文案键。

验证：

```bash
npm run check:mapping-mode
npx vue-tsc --noEmit --skipLibCheck
npm run build
```

结果：

- MappingMode 静态保护检查通过。
- 前端类型检查通过。
- 前端生产构建通过。

已完成 SQL 初始化/迁移脚本复核：

- `sys_mapping_rule` 初始化使用 `ON DUPLICATE KEY UPDATE`，重复执行时按 `uk_rule_code` 更新内置规则，不再因 `DEFAULT_STATIC_VALUE` 等内置编码重复直接失败。
- `sys_mapping_rule_template` 初始化使用 `ON DUPLICATE KEY UPDATE`，重复执行时按 `uk_mapping_rule_template_code` 更新模板。
- 默认值兼容迁移已收紧：当旧版 `sys_api_request_field.value_mapping_id` 存在时，以值映射迁移优先，不再被后续 `default_value` 迁移覆盖成 `STATIC_VALUE`。
- `sys_api_request_field.value_mapping_id` 仍要求在 DML 执行之后再由 DDL Part 2 删除，执行顺序保持不变。

验证：

```bash
git diff --check
```

结果：SQL 与文档改动无空白格式问题。

已完成保存链路与 apiFilter 大回归：

```bash
mvn test -pl data-gateway-server -am -Dtest=MappingPluginStructureTest,MappingRuntimeRulePluginRegistryTest,MappingRuleBindingSlotTest,MappingRuleConfigParserTest,MappingRuleSkeletonProviderTest,MappingRuleSkeletonPluginRegistryTest,MappingRuleTemplateServiceImplTest,MappingRuleServiceImplTest,TransformTaskServiceImplFieldMappingTest,MappingRuleTemplateStructureTest,MappingModeEnumTest,MappingModePluginRegistryTest,MappingPluginPipelineTest,MappingPlanCompilerTest,MappingPlanExecutorTest,DataTransformFieldMappingExecutorTest,RpcRequestDataSchemaMappingApiFilterTest,TransformTaskInstanceRpcResponseDataFilterTest,TransformTaskInstanceRpcResponseHandleApiFilterTest,DefaultApiFilterChainTest,DataTransformPassThroughExecutorRequestBodyTest,MappingResolverCompatibilityTest -Dsurefire.failIfNoSpecifiedTests=false
npm run check:mapping-mode
npx vue-tsc --noEmit --skipLibCheck
npm run build
git diff --check
```

结果：

- 后端 mapping + apiFilter + 保存链路回归通过：241 个测试通过，0 失败，0 错误。
- 前端 MappingMode 静态保护检查通过。
- 前端类型检查通过。
- 前端生产构建通过。
- 后端与前端 diff 空白检查通过。

已收紧规则骨架与规则类字段一致性：

- `MappingRuleSkeletonPluginRegistry` 启动校验继续以各规则类 `Fields` 为不可变字段契约。
- 已覆盖规则类实际属性、规则类 `Fields`、骨架展示字段、规则配置允许/必填字段的一致性。
- 新增模板参数字段校验：`paramSpecs()` 中声明的模板参数名也必须来自对应规则类 `Fields`，仅允许 `sourceFieldPath`、`sourceFieldPaths` 这类受控绑定参数作为例外。
- 新增回归用例，错误模板参数名会在注册表构造阶段失败，避免新增规则骨架时把模板参数写成规则类不存在的字段。

验证：

```bash
mvn test -pl data-gateway-server -am -Dtest=MappingRuleSkeletonPluginRegistryTest,MappingPluginStructureTest -Dsurefire.failIfNoSpecifiedTests=false
```

结果：35 个测试通过，0 失败，0 错误。

已收紧规则模板页规则类型默认来源：

- `MappingRuleTemplateEditModal` 的规则类型下拉选项改为从已加载的规则骨架推导；后端 `/admin/mapping-rule-template/skeleton/list` 可用时以后端骨架顺序为准。
- 新建规则模板不再由列表页预设 `COMPOSE`，弹窗在骨架加载完成后使用第一个可用规则类型作为默认值，并按该骨架生成默认 `ruleConfig` 与 `templateParams`。
- 规则骨架返回的结构字段按后端协议处理，前端仅允许新建时选择规则类型和规则结构；骨架字段名、组件、占位符、候选项和生成出的 `ruleConfig` 不允许手工修改。
- 编辑已有规则模板时锁定规则类型和规则结构，避免把已存在模板的规则协议切换到另一套骨架。
- 保存规则模板前重新按当前骨架状态生成 `ruleConfig`，避免保存被前端临时状态或旧 JSON 污染的结构。
- 生产链路不存在离线场景，规则骨架接口不可用时不再回退到前端内置骨架；页面提示加载失败，并禁用规则模板/规则实例保存。
- 规则实例页的规则类型下拉和规则模板/规则实例查询表单规则类型下拉也改为从后端骨架推导，接口不可用时清空规则类型数据源并显式提示。
- 规则实例页保持“规则模板列表”作为规则配置来源，不直接使用规则骨架生成实例 `ruleConfig`，避免模板定义和实例配置职责混在一起。
- 规则实例页不再使用前端内置模板生成 `ruleConfig` 或模板参数；规则模板下拉必须来自后端 `/admin/mapping-rule-template/list`，接口失败时提示错误。
- 前端已删除未使用的内置规则骨架、内置规则配置模板和内置模板参数兜底常量，避免后续误用旧协议。
- `mapping-rule.json` 与 `mapping-rule-template.json` 的规则类型查询下拉不再保留本地枚举数据，运行时统一由后端规则骨架注入数据源。

验证：

```bash
npm run check:mapping-mode
npx vue-tsc --noEmit --skipLibCheck
npm run build
```

结果：

- MappingMode 静态保护检查通过。
- 前端类型检查通过。
- 前端生产构建通过。

已移除 `DefaultValueType.FIELD_MAPPING` 默认值来源协议：

- `feat-basic-mapping-mysql-dml.sql` 已将旧 `sys_api_request_field.default_value` 迁移到 `sys_field_mapping.static_value`，并把字段映射模式置为 `STATIC_VALUE`。
- 上线后按一次性迁移处理，不再把 `DefaultValueType.FIELD_MAPPING` 作为长期兼容协议保留。
- 运行时默认值只走字段映射 `mapping_mode=STATIC_VALUE/static_value` 或显式 `DefaultValueRule.type=STATIC`。
- `DefaultValueType.FIELD_MAPPING` 枚举值与 `DefaultValueRule.fieldMappingValue(...)` 工厂方法已删除。
- `MappingPlanCompiler` 不再把目标字段 `defaultValue` 编译进 `MappingFieldStep`，`MappingPluginPipeline` 不再从 `MappingFieldStep.defaultValue` 生成旧兜底默认值规则。
- `MappingFieldStep` 已移除旧 `defaultValue` 字段，并补充字段级语义注释，明确它是插件管线执行步骤，不是旧 resolver 的 `DataFieldMapping` 入参。
- `MappingPlanExecutor` 已统一走 `executePluginMapping`，不再构造 `List<DataFieldMapping>`，也不再保留 `executeObject/executeArray` 兼容 resolver 分支。
- `DataFieldMappingTransfer` 不再从目标 API 字段 `defaultValue` 生成运行期默认值，避免旧辅助路径误把 API 字段定义默认值当作字段映射默认值。
- `FieldMappingRepositoryImpl` 不再把 `ApiResponseField.defaultValue` 复制到运行期字段对象，避免响应映射链路继续携带旧 API 字段默认值参与映射执行。
- `StaticDefaultValuePlugin` 只支持 `DefaultValueRule.type=STATIC`。
- 后端 `DefaultRuleSkeletonPlugin` 已从规则骨架返回值中移除 `FIELD_MAPPING` 子类型。
- 前端已移除本地规则骨架兜底，不再维护 `FIELD_MAPPING` 子类型或其他规则骨架副本。
- `MappingRuleSkeletonPluginRegistryTest` 增加保护断言：默认值规则骨架不暴露 `FIELD_MAPPING` 子类型，解析规格也不再包含 `DEFAULT:FIELD_MAPPING`。

验证：

```bash
mvn test -pl data-gateway-server -am -Dtest=MappingPlanCompilerTest,MappingPluginPipelineTest,MappingPlanExecutorTest,MappingResolverCompatibilityTest,MappingRuleSkeletonPluginRegistryTest,MappingRuleConfigParserTest,MappingModePluginRegistryTest -Dsurefire.failIfNoSpecifiedTests=false
npm run check:mapping-mode
npx vue-tsc --noEmit --skipLibCheck
npm run build
```

结果：

- 后端聚焦回归：116 个测试通过，0 失败，0 错误。
- MappingMode 静态保护检查通过。
- 前端类型检查通过。
- 前端生产构建通过。

已完成规则骨架协议保护与 `STRING_LOWER_CASE` 补齐验证：

```bash
mvn test -pl data-gateway-server -am -Dtest=MappingRuleSkeletonPluginRegistryTest,MappingPluginStructureTest,MappingRuntimeRulePluginRegistryTest,MappingPluginPipelineTest -Dsurefire.failIfNoSpecifiedTests=false
```

结果：

- 后端协议保护与运行时聚焦回归：76 个测试通过，0 失败，0 错误。

本轮补齐 `STRING_LOWER_CASE` 并收紧默认注册路径后，已重新完成前端规则页验证：

```bash
npm run check:mapping-mode
npx vue-tsc --noEmit --skipLibCheck
npm run build
```

结果：

- MappingMode 静态保护检查通过。
- 前端类型检查通过。
- 前端生产构建通过。

## 运行态手工冒烟清单

本地暂时无法联调时，先按以下清单作为环境恢复后的运行态验收脚本。执行时需要打开浏览器 Network，确认页面数据源都来自后端接口，不使用前端本地兜底。

### 预置检查

- 打开规则模板管理页，确认调用 `/admin/mapping-rule-template/skeleton/list`，返回 `DEFAULT`、`CONDITION`、`COMPOSE`、`TYPE_CONVERSION` 规则骨架。
- 打开任务字段映射配置页，确认调用 `/admin/mapping-rule-template/mode/list`，返回 `SOURCE_VALUE`、`STATIC_VALUE`、`VALUE_MAPPING`、`ADVANCED` 及对应 capability。
- 模拟规则骨架接口失败，规则模板和规则实例弹窗应提示加载失败，并禁用保存。
- 模拟模式能力接口失败，任务字段映射应提示取值模式加载失败，并禁用新增/编辑映射。

### 规则模板管理

- 新建默认值规则模板：选择 `DEFAULT`，切换静态值/配置键/表达式结构，确认 `ruleConfig` 只读且由骨架生成，`templateParams` 自动同步。
- 新建条件规则模板：选择 `CONDITION`，切换等于、非空、包含等结构，确认 `leftPath/operator/rightValue` 与后端骨架一致。
- 新建合成规则模板：选择 `COMPOSE`，确认 `sourceFieldPaths/separator/template` 参数生成正确，`sourceFieldPaths` 使用受控绑定参数。
- 新建类型转换规则模板：选择 `TYPE_CONVERSION`，确认日期格式、小数精度、布尔标准化、数字类型、字符串转小写结构都能生成正确参数。
- 编辑已有规则模板，确认规则类型和规则结构不可切换，只允许调整模板名称、排序、状态、备注和允许编辑的参数展示属性。

### 规则实例管理

- 打开规则实例页，确认规则类型下拉来自后端骨架，不保留本地枚举兜底。
- 新建规则时选择规则模板，确认只从 `/admin/mapping-rule-template/list` 加载启用模板。
- 选择模板后，确认只带出规则名称、规则类型、`sourceTemplateId`、`ruleConfig` 和 `templateParams`，不自动把模板编码写入 `ruleCode`。
- 使用已存在的 `ruleCode` 保存，确认前端展示后端错误提示 `规则编码已存在`，后端不再落到数据库唯一索引异常。
- 模板列表接口失败时，规则模板下拉为空并提示错误，不能通过前端内置模板继续保存。

### 任务字段映射

- 新建 `SOURCE_VALUE` 映射，确认可配置源字段、目标字段、默认值规则、类型转换规则；静态值和值映射字段不会提交。
- 新建 `STATIC_VALUE` 映射，确认静态值必填，源字段仅满足当前表结构必填但不参与重复判断；默认值、值映射、条件、合成规则不会提交。
- 新建 `VALUE_MAPPING` 映射，确认值映射规则必填；默认值、条件、合成、类型转换和规则快照不会提交。
- 新建 `ADVANCED` 映射，确认条件、合成、默认值、类型转换规则按 capability 展示，保存时写入 `transformExpr` 快照。
- 在请求映射列表内构造相同 `targetFieldId + mappingMode + 模式有效配置`，确认前端拦截重复映射。
- 绕过前端直接提交重复请求/响应映射，确认后端保存和更新都拒绝，并返回第几条字段映射重复。
- 构造同一目标字段但不同 `mappingMode` 的映射，确认允许保存。
- 构造两个 `STATIC_VALUE` 映射，`sourceFieldId` 不同但 `targetFieldId/staticValue/typeConversionRuleId/transformExpr` 相同，确认被判定重复。

### 运行链路抽查

- 启用请求映射，触发一次任务执行，确认 `requestMappingId` 加载的字段映射进入 `MappingPluginPipeline`。
- 启用响应映射，触发一次 RPC 响应转换，确认使用 `responseMappingId` 加载保存后的响应字段映射，不回退读取 API 响应字段结构。
- 验证 `STATIC_VALUE` 旧默认值迁移后的字段，运行时走 `mapping_mode=STATIC_VALUE/static_value`。
- 验证显式默认值规则，运行时走 `DefaultValueRule.type=STATIC`，不再依赖 `DefaultValueType.FIELD_MAPPING`。

## 剩余待办

1. 本地环境恢复后按“运行态手工冒烟清单”补充一次前后端联调验证，并把实际结果回填到本计划。
2. 下一次真实新增规则时，以阶段四流程作为验收模板，确认普通规则扩展不再修改 `MappingRuleSkeletonProvider`。
