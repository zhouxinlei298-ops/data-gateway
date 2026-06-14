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

状态：待实施。

当前 `MappingRuleSkeletonFieldNames` 同时承载了两类内容：

1. 规则配置模型的稳定 JSON 字段名，例如 `MappingConditionRule.leftPath`、`operator`、`rightValue`。
2. 规则骨架或模板绑定使用的参数名，例如 `sourceFieldPath`、`sourceFieldPaths`。

这会导致新增规则时需要同时修改规则类、规则骨架插件和中心字段常量类。更理想的边界是：稳定字段名跟随规则类，不稳定展示定义留在规则骨架插件。

### 不可变字段名跟随规则类

规则类的 JSON 字段名属于稳定契约，应在对应规则类旁边定义，避免骨架层重新声明一份。

建议形态：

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

同理：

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

建议后续拆出：

```java
public final class RuleTemplateBindingParams {
    public static final String SOURCE_FIELD_PATH = "sourceFieldPath";
    public static final String SOURCE_FIELD_PATHS = "sourceFieldPaths";

    public static String placeholder(String name) {
        return "${" + name + "}";
    }
}
```

迁移后，`MappingRuleSkeletonFieldNames` 可以逐步缩小为仅保留兼容入口，最终删除或改名为更准确的模板工具类。

### 泛型化作为第二阶段

可以进一步把骨架插件定义成带规则模型类型的接口：

```java
public interface MappingRuleSkeletonPlugin<T> {
    MappingRuleType ruleType();

    Class<T> ruleClass();
}
```

但泛型只能表达“插件对应哪个规则类”，不能天然解决字段名稳定契约问题。字段名仍需要规则类字段常量、字段描述符或注解元数据承载。

因此推荐顺序：

1. 先把字段名常量归位到规则类。
2. 再考虑 `MappingRuleSkeletonPlugin<T>` 泛型化。
3. 最后再评估是否用字段描述符或注解自动生成 `RuleConfigSpec`。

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

### 阶段三：目录边界收敛

状态：待确认后实施。

当前仍有一部分执行插件类位于 `mapping/` 根包，例如：

- `TypeConversionPlugin`
- `DefaultMappingConditionEvaluator`
- `TemplateValueComposer`
- `DefaultValueProvider`
- 各类型转换插件

后续可继续收敛目录：

```text
mapping/plugin/
  condition/
  compose/
  defaultvalue/
  typeconversion/
```

建议迁移策略：

1. 先新增目标 package，迁移接口和实现类。
2. 保持类名不变，批量修正 import。
3. 不改变 public API、JSON 协议与执行顺序。
4. 补结构测试，确保 Spring 扫描到所有插件。
5. 跑映射相关单测后，再清理旧 package 遗留 import。

是否立即迁移需要权衡：目录会更清晰，但会产生较多 import 变更。若当前目标是降低设计风险，建议先完成计划文档和结构测试；若当前目标是统一插件目录，则进入该阶段。

### 阶段四：新增规则骨架开发流程固化

状态：待实施。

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

## 风险与约束

- `MappingModeEnum` 是保存和执行的主轴，能力矩阵调整会改变线上映射行为，必须有回归测试。
- `MappingRuleSkeletonPlugin` 负责前端骨架协议，字段名变更会影响模板和前端渲染，必须保持兼容或提供迁移。
- `isTemplateParamResolved` 不能只放在模板解析器里，否则新增规则时会出现解析器感知所有规则结构的问题。
- 执行插件目录迁移会引入较多 package/import 变更，应独立提交，避免和行为修改混在一起。
- 规则类字段常量迁移时，必须保证 JSON 字段名不变；这是代码收紧，不是协议变更。
- `MappingRuleSkeletonFieldNames` 不能一次性删除，应先保持兼容，再逐步迁移引用到规则类字段常量和模板绑定参数类。

## 当前建议

短期先以当前实现为基线：

- 保留 `MappingRuleSkeletonProvider` 作为统一入口。
- 保留 `skeleton` 目录承载规则骨架插件。
- 保留 `mode` 目录承载模式行为插件。
- 下一步优先做规则字段契约收紧：把稳定字段名迁回对应规则类，`MappingRuleSkeletonFieldNames` 只保留模板绑定工具或逐步退场。
- 暂不强制迁移执行插件到统一 `plugin` 目录，先通过文档和测试固定边界。

下一步如果继续推进目录统一，再单独执行阶段三，避免把结构迁移和行为调整耦合在一次变更里。
