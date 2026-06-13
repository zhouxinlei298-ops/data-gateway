# Mapping Plan Extension Implementation Plan

> **📌 文档定位**　类型：规划记录 · 受众：回溯决策与迁移背景 · 状态：历史规划（实施情况以代码为准）· 真相源：代码

> **For agentic workers:** This plan is intentionally scoped to the current `DataFieldMapping` parameter structure only. Do not expand it into generic JSONPath, expression mapping, or arbitrary nested-object mapping during implementation.

**Goal:** Introduce a compiled mapping plan layer for the existing `DataFieldMapping` structure so request mapping can be cached, tested, and previewed without changing current mapping semantics.

**Architecture:** Keep `DataTransformFieldMappingExecutor` as orchestration. Compile `FieldMapping` into `CompiledMappingPlan`, then let `MappingPlanExecutor` convert the plan back into `DataFieldMapping` and delegate execution to `DataMappingRequestResolver`.

**Compatibility rule:** The first implementation must produce the same result as `DataFieldMappingTransfer + DataMappingRequestResolver`.

**Value mapping rule:** `DataFieldMapping` already contains `valueMapping`, and `DataMappingRequestResolver` already applies it. The compiled plan must only preserve and pass through `valueMapping`; do not introduce a second value-mapping execution path.

**Resolver change rule:** Do not change `DataMappingRequestResolver` behavior in the compatibility phase. If edits are needed, limit them to non-behavioral extraction or public adapter helpers that preserve current outputs exactly.

---

## Supported Structure

Only these structures are in scope:

- Flat scalar field:
  - `paramCode=objectId`
  - `paramPath=/id`
  - `paramType=STRING|NUMBER|BOOLEAN|LOCAL_DATE|LOCAL_DATE_TIME|BIG_DECIMAL`
  - optional `valueMapping`
- One-level array object parent:
  - `paramCode=files`
  - `paramPath=/files`
  - `paramType=ARRAY`
- One-level array object child:
  - `paramCode=files.fileId`
  - `paramPath=/files/fileId`
  - `paramType=ARRAY_STRING|ARRAY_NUMBER|ARRAY_BOOLEAN|ARRAY_LOCAL_DATE|ARRAY_LOCAL_DATE_TIME|ARRAY_BIG_DECIMAL`

Out of scope:

- Arbitrary-depth object paths such as `/user/profile/id`
- Nested arrays such as `/files/tags/tagId`
- Expression mapping, conditional mapping, computed fields
- Changing current source-value type conversion behavior

---

## Example

Input mapping:

```json
[
  {
    "paramCode": "id",
    "paramPath": "/id",
    "paramType": "NUMBER"
  },
  {
    "paramCode": "socialCreditCode",
    "paramPath": "/socialCreditCode",
    "paramType": "STRING"
  },
  {
    "paramCode": "files",
    "paramPath": "/files",
    "paramType": "ARRAY"
  },
  {
    "paramCode": "files.fileId",
    "paramPath": "/files/fileId",
    "paramType": "ARRAY_STRING"
  },
  {
    "paramCode": "files.fileName",
    "paramPath": "/files/fileName",
    "paramType": "ARRAY_STRING"
  },
  {
    "paramCode": "files.fileUrl",
    "paramPath": "/files/fileUrl",
    "paramType": "ARRAY_STRING"
  }
]
```

Source body:

```json
{
  "id": 1001,
  "socialCreditCode": "91330000MA",
  "files": [
    {
      "fileId": "f-1",
      "fileName": "license.pdf",
      "fileUrl": "https://example.com/license.pdf"
    }
  ]
}
```

Expected mapped body:

```json
{
  "id": 1001,
  "socialCreditCode": "91330000MA",
  "files": [
    {
      "fileId": "f-1",
      "fileName": "license.pdf",
      "fileUrl": "https://example.com/license.pdf"
    }
  ]
}
```

---

## File Structure

- Create: `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingFieldStep.java`
- Create: `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/CompiledMappingPlan.java`
- Create: `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPlanCompiler.java`
- Create: `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPlanExecutor.java`
- Modify: `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/executor/DataTransformFieldMappingExecutor.java`
- Modify: `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/constant/GatewayConstant.java`
- Test: `data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPlanCompilerTest.java`
- Test: `data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPlanExecutorTest.java`
- Test: `data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/executor/DataTransformFieldMappingExecutorTest.java`

---

## Task 1: Add Plan Model

Create `MappingFieldStep`:

```java
@Getter
@Builder
public class MappingFieldStep implements Serializable {

    private static final long serialVersionUID = 610508020041493414L;

    private final String sourceFieldPath;
    private final String targetCode;
    private final String targetTypeCode;
    private final boolean required;
    private final String defaultValue;
    private final Map<String, String> valueMapping;
}
```

Create `CompiledMappingPlan`:

```java
@Getter
@Builder
public class CompiledMappingPlan implements Serializable {

    private static final long serialVersionUID = -4434533911547115377L;

    private final Long mappingId;
    private final List<MappingFieldStep> steps;
}
```

Create compiler:

```java
@Component
public class MappingPlanCompiler {

    public CompiledMappingPlan compile(Long mappingId, List<FieldMapping> mappings) {
        List<MappingFieldStep> steps = mappings.stream()
                .map(this::compileStep)
                .toList();
        return CompiledMappingPlan.builder()
                .mappingId(mappingId)
                .steps(steps)
                .build();
    }

    private MappingFieldStep compileStep(FieldMapping mapping) {
        ApiRequestField source = mapping.getSourceField();
        ApiRequestField target = mapping.getTargetField();
        return MappingFieldStep.builder()
                .sourceFieldPath(source == null ? null : source.getFieldPath())
                .targetCode(target == null ? null : target.getFieldCode())
                .targetTypeCode(target == null ? null : target.getFieldType())
                .required(Boolean.TRUE.equals(target != null ? target.getRequired() : null))
                .defaultValue(target == null ? null : target.getDefaultValue())
                .valueMapping(target == null ? null : target.getValueMapping())
                .build();
    }
}
```

Focused test:

```java
@Test
void compilePreservesCurrentFieldPathAndTargetFieldMetadata() {
    MappingPlanCompiler compiler = new MappingPlanCompiler();
    FieldMapping mapping = new FieldMapping()
            .setSourceField(new ApiRequestField().setFieldPath("/files/fileId"))
            .setTargetField(new ApiRequestField()
                    .setFieldCode("files.fileId")
                    .setFieldType(FieldTypeEnum.ARRAY_STRING.getCode())
                    .setRequired(false));

    CompiledMappingPlan plan = compiler.compile(10L, List.of(mapping));

    MappingFieldStep step = plan.getSteps().getFirst();
    assertThat(step.getSourceFieldPath()).isEqualTo("/files/fileId");
    assertThat(step.getTargetCode()).isEqualTo("files.fileId");
    assertThat(step.getTargetTypeCode()).isEqualTo(FieldTypeEnum.ARRAY_STRING.getCode());
}
```

---

## Task 2: Add Resolver-Backed Executor

`MappingPlanExecutor` must delegate to `DataMappingRequestResolver`:

```java
@Component
public class MappingPlanExecutor {

    public Object execute(Object sourceBody, SchemaFieldTypeEnum sourceBodyType, CompiledMappingPlan plan) {
        List<DataFieldMapping> requestFields = toDataFieldMappings(plan);
        JsonNode sourceNode = sourceBody instanceof JsonNode jsonNode
                ? jsonNode
                : DataMappingRequestResolver.OBJECT_MAPPER.valueToTree(sourceBody);
        if (sourceBodyType != null && sourceBodyType.isJsonArray()) {
            return DataMappingRequestResolver.parseJsonToList(sourceNode, requestFields);
        }
        return DataMappingRequestResolver.parseJsonToMap(sourceNode, requestFields);
    }

    private List<DataFieldMapping> toDataFieldMappings(CompiledMappingPlan plan) {
        return plan.getSteps().stream()
                .map(step -> DataFieldMapping.builder()
                        .paramCode(step.getTargetCode())
                        .paramType(step.getTargetTypeCode())
                        .required(step.isRequired())
                        .paramPath(step.getSourceFieldPath())
                        .defaultValue(step.getDefaultValue())
                        .valueMapping(step.getValueMapping())
                        .build())
                .toList();
    }
}
```

`DataMappingRequestResolver` change scope for this task:

- Allowed: no changes.
- Allowed if necessary: extract existing private conversion logic into package-private/public helper methods without changing output.
- Not allowed: changing slash-path semantics.
- Not allowed: changing collection reconstruction behavior.
- Not allowed: changing default value parsing.
- Not allowed: changing `valueMapping` application order.
- Not allowed: adding condition/default-expression/type-conversion plugin execution inside this resolver.

Compatibility tests:

```java
@Test
void executePreservesFlatFieldMappingShape() {
    CompiledMappingPlan plan = CompiledMappingPlan.builder()
            .mappingId(10L)
            .steps(List.of(
                    step("/id", "objectId", FieldTypeEnum.NUMBER),
                    step("/projectCode", "projectCode", FieldTypeEnum.STRING),
                    MappingFieldStep.builder()
                            .sourceFieldPath("/subjectType")
                            .targetCode("subjectType")
                            .targetTypeCode(FieldTypeEnum.STRING.getCode())
                            .required(false)
                            .valueMapping(Map.of("1", "ENTERPRISE"))
                            .build(),
                    step("/finishDateTime", "finishDateTime", FieldTypeEnum.LOCAL_DATE_TIME)))
            .build();

    Object result = executor.execute(
            Map.of(
                    "id", 1001,
                    "projectCode", "P-001",
                    "subjectType", "1",
                    "finishDateTime", "2026-06-09 10:30:00"),
            SchemaFieldTypeEnum.JSON,
            plan);

    assertThat(result).isEqualTo(Map.of(
            "objectId", 1001,
            "projectCode", "P-001",
            "subjectType", "ENTERPRISE",
            "finishDateTime", "2026-06-09 10:30:00"));
}

@Test
void executePreservesOneLevelFilesCollectionMappingShape() {
    CompiledMappingPlan plan = CompiledMappingPlan.builder()
            .mappingId(10L)
            .steps(List.of(
                    step("/id", "id", FieldTypeEnum.NUMBER),
                    step("/socialCreditCode", "socialCreditCode", FieldTypeEnum.STRING),
                    step("/files", "files", FieldTypeEnum.ARRAY),
                    step("/files/fileId", "files.fileId", FieldTypeEnum.ARRAY_STRING),
                    step("/files/fileName", "files.fileName", FieldTypeEnum.ARRAY_STRING),
                    step("/files/fileUrl", "files.fileUrl", FieldTypeEnum.ARRAY_STRING)))
            .build();

    Object result = executor.execute(
            Map.of(
                    "id", 1001,
                    "socialCreditCode", "91330000MA",
                    "files", List.of(Map.of(
                            "fileId", "f-1",
                            "fileName", "license.pdf",
                            "fileUrl", "https://example.com/license.pdf"))),
            SchemaFieldTypeEnum.JSON,
            plan);

    assertThat(result).isEqualTo(Map.of(
            "id", 1001,
            "socialCreditCode", "91330000MA",
            "files", List.of(Map.of(
                    "fileId", "f-1",
                    "fileName", "license.pdf",
                    "fileUrl", "https://example.com/license.pdf"))));
}

private static MappingFieldStep step(String sourcePath, String targetCode, FieldTypeEnum type) {
    return MappingFieldStep.builder()
            .sourceFieldPath(sourcePath)
            .targetCode(targetCode)
            .targetTypeCode(type.getCode())
            .required(false)
            .build();
}
```

---

## Task 3: Wire Into `DataTransformFieldMappingExecutor`

Inject compiler and executor:

```java
@Autowired
private MappingPlanCompiler mappingPlanCompiler;

@Autowired
private MappingPlanExecutor mappingPlanExecutor;
```

Replace direct request body transformation:

```java
Object transformBodyData = transformRequestBody(
        requestSchemaBody,
        schemaBodyType,
        fieldMappingList,
        requestDataSchemaDefinition);
```

with:

```java
CompiledMappingPlan mappingPlan = getOrCompileMappingPlan(
        exchange,
        transformTask.getRequestMappingId(),
        fieldMappingList);
Object mappedBody = mappingPlanExecutor.execute(requestSchemaBody, schemaBodyType, mappingPlan);
Object transformBodyData = applyRequestDataSchema(requestDataSchemaDefinition, mappedBody);
```

Add `applyRequestDataSchema(...)` as a protected helper in `AbstractDataTransformExecutor` so schema application remains owned by the base executor.

---

## Task 4: Add Request-Scoped Plan Cache

Add constant:

```java
public static final String GATEWAY_COMPILED_MAPPING_PLAN_CACHE = "gateway_compiled_mapping_plan_cache";
```

Add helper:

```java
private CompiledMappingPlan getOrCompileMappingPlan(ServerApiDataExchange exchange,
                                                    Long mappingId,
                                                    List<FieldMapping> fieldMappingList) {
    Map<String, CompiledMappingPlan> cache = getRequestScopedCache(
            exchange,
            GatewayConstant.GATEWAY_COMPILED_MAPPING_PLAN_CACHE);
    return cache.computeIfAbsent(String.valueOf(mappingId),
            key -> mappingPlanCompiler.compile(mappingId, fieldMappingList));
}
```

---

## Mermaid Flow

```mermaid
flowchart LR
    A["FieldMappingRepository"] --> B["MappingPlanCompiler"]
    B --> C["CompiledMappingPlan"]
    C --> D["MappingPlanExecutor"]
    D --> E["DataFieldMapping"]
    E --> F["DataMappingRequestResolver"]
    F --> G["Mapped Body"]
    G --> H["Target Request Schema"]
    H --> I["TaskRpcRequest BODY"]
```

---

## ADR: Scope Mapping Plan To Current Parameter Structure

**Status:** Proposed

**Context:** Current request mapping already has a stable structure based on `paramCode`, `paramPath`, and `paramType`. The confirmed complex case is a one-level array object such as `files.fileId -> /files/fileId`.

**Decision:** Build the first compiled mapping plan around the existing structure only. `MappingPlanExecutor` delegates to `DataMappingRequestResolver` instead of replacing path parsing and collection reconstruction.

**Consequences:**

- Positive: Existing mappings remain compatible.
- Positive: Request-scoped compilation cache can be added without behavior drift.
- Positive: Tests can lock the exact flat-field and one-level array behavior.
- Negative: Generic nested object mapping remains unsupported.
- Negative: Future type conversion or expression mapping requires a separate ADR and tests.

---

## Future Phase: Field-Level Plugin Pipeline

After the resolver-backed compatibility phase is stable, advanced mapping can be added as a field-level plugin pipeline. Keep this as a second phase so current `DataFieldMapping` behavior does not drift.

### Execution Order

```mermaid
flowchart LR
    A["CompiledMappingPlan"] --> B["MappingFieldStep"]
    B --> C["ConditionEvaluator"]
    C -->|skip=false| D["ValueProvider"]
    D --> E["DefaultValueProvider"]
    E --> F["ValueComposer"]
    F --> G["ValueMapping"]
    G --> H["TypeConversionPlugin"]
    H --> I["Target Field Value"]
```

Recommended order:

1. `ConditionEvaluator`: decide whether this field should be mapped.
2. `ValueProvider`: read source value by slash path.
3. `DefaultValueProvider`: fill missing value from static/env/expression default.
4. `ValueComposer`: combine multiple source fields when configured.
5. `ValueMapping`: keep existing `DataFieldMapping.valueMapping` semantics.
6. `TypeConversionPlugin`: normalize date, money, boolean, and number output.

### Rule Model

Extend `MappingFieldStep` only after compatibility tests pass:

```java
@Getter
@Builder
public class MappingFieldStep implements Serializable {

    private final String sourceFieldPath;
    private final List<String> sourceFieldPaths;
    private final String targetCode;
    private final String targetTypeCode;
    private final boolean required;
    private final String defaultValue;
    private final Map<String, String> valueMapping;

    private final MappingConditionRule conditionRule;
    private final DefaultValueRule defaultValueRule;
    private final ComposeRule composeRule;
    private final TypeConversionRule typeConversionRule;
}
```

Default value examples:

Existing target field default value source:

```json
{
  "defaultValue": "UNKNOWN",
  "defaultValueType": "FIELD_MAPPING"
}
```

```json
{
  "defaultValueRule": {
    "type": "STATIC",
    "value": "UNKNOWN"
  }
}
```

```json
{
  "defaultValueRule": {
    "type": "ENV",
    "key": "gateway.default.sourceSystem"
  }
}
```

```json
{
  "defaultValueRule": {
    "type": "EXPRESSION",
    "expression": "now('yyyy-MM-dd HH:mm:ss')"
  }
}
```

Condition example:

```json
{
  "conditionRule": {
    "leftPath": "/status",
    "operator": "EQ",
    "rightValue": "PAID"
  },
  "sourceFieldPath": "/paymentTime",
  "targetCode": "paymentTime"
}
```

Multi-source compose example:

```json
{
  "sourceFieldPaths": ["/firstName", "/lastName"],
  "targetCode": "fullName",
  "composeRule": {
    "type": "TEMPLATE",
    "template": "${firstName} ${lastName}"
  }
}
```

Type conversion examples:

```json
{
  "typeConversionRule": {
    "type": "DATE_FORMAT",
    "sourcePattern": "yyyyMMdd",
    "targetPattern": "yyyy-MM-dd"
  }
}
```

```json
{
  "typeConversionRule": {
    "type": "DECIMAL_SCALE",
    "scale": 2,
    "roundingMode": "HALF_UP"
  }
}
```

### Plugin Interfaces

```java
public interface MappingConditionEvaluator {

    boolean supports(MappingConditionRule rule);

    boolean shouldMap(MappingExecutionContext context, MappingFieldStep step);
}
```

```java
public interface DefaultValueProvider {

    boolean supports(DefaultValueRule rule);

    Object provide(MappingExecutionContext context, MappingFieldStep step);
}
```

```java
public interface ValueComposer {

    boolean supports(ComposeRule rule);

    Object compose(MappingExecutionContext context, MappingFieldStep step);
}
```

```java
public interface TypeConversionPlugin {

    boolean supports(TypeConversionRule rule);

    Object convert(Object value, MappingExecutionContext context, MappingFieldStep step);
}
```

Execution context:

```java
public record MappingExecutionContext(
        JsonNode sourceNode,
        Map<String, Object> environment,
        Clock clock) {
}
```

### Safety Rules

- Keep expression defaults as a small whitelist-based DSL first, such as `now(pattern)` and `uuid()`.
- If SpEL is introduced, use `SimpleEvaluationContext` and explicitly whitelist functions.
- Environment defaults must read from an allowed configuration namespace, not arbitrary OS env variables.
- Type conversion plugins should be deterministic and side-effect free.
- Plugins must not call blocking IO in the `/openapi/**` hot path.

---

## Phase 2: Execution Context And Readers

**Status:** Implemented

**Goal:** Extract source/target value reading out of `MappingPlanExecutor` so trace and future plugins can share one execution context.

### Added Files

- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingExecutionContext.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingValueReader.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingTargetReader.java`
- `data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingValueReaderTest.java`
- `data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingTargetReaderTest.java`

### Context Shape

```java
public record MappingExecutionContext(
        JsonNode sourceNode,
        SchemaFieldTypeEnum sourceBodyType,
        Object mappedBody,
        CompiledMappingPlan plan) {
}
```

### Supported Reads

Source slash paths:

```text
/userCode
/organizationList
/organizationList/objectId
/files/fileId
```

Target codes:

```text
userCode
organizationList.objectId
files.fileId
```

Array body aggregation:

```json
[
  {"userCode": "U-001"},
  {"userCode": "U-002"}
]
```

Trace reader output:

```json
["U-001", "U-002"]
```

### Compatibility Rule

`MappingPlanExecutor.execute(...)` still delegates to `DataMappingRequestResolver`. Phase 2 only changes how `executeWithTrace(...)` reads source and target values for explanation.

### ADR: Add Plugins After Compatibility

**Status:** Future

**Context:** Advanced mapping rules are useful, but adding them before preserving current behavior risks breaking existing slash-path and collection mappings.

**Decision:** Add field-level plugins only after `CompiledMappingPlan -> DataMappingRequestResolver` compatibility is tested. Plugins operate on `MappingFieldStep` and `MappingExecutionContext`, not directly inside `DataTransformFieldMappingExecutor`.

**Consequences:**

- Positive: Advanced rules become independently testable.
- Positive: Executor remains orchestration-focused.
- Positive: Compatibility behavior has a clear baseline.
- Negative: Requires explicit rule metadata beyond current `DataFieldMapping`.
- Negative: Expression defaults need governance to avoid unsafe dynamic execution.

---

## Phase 3: Field-Level Plugin Pipeline Skeleton

**Status:** Implemented

**Goal:** Add field-level plugin contracts and a preview pipeline for advanced mapping rules without changing resolver-backed production mapping behavior.

### Added Files

- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/DefaultValueType.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/DefaultValueRule.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingConditionOperator.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingConditionRule.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/ComposeRuleType.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/ComposeRule.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/TypeConversionType.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/TypeConversionRule.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingConditionEvaluator.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/DefaultValueProvider.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/ValueComposer.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/TypeConversionPlugin.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPluginPipeline.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPluginResult.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/SafeExpressionDefaultValueProvider.java`
- `data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPluginPipelineTest.java`

### Modified Files

- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingFieldStep.java`

### Pipeline Boundary

`MappingPluginPipeline` currently runs as a field-level preview/extension pipeline. It does not replace:

- `MappingPlanExecutor.execute(...)`
- `DataMappingRequestResolver`
- current `DataFieldMapping.valueMapping` execution in production mapping

The resolver-backed compatibility path remains the production mapping path.

### Default Value Sources

`DefaultValueType` now distinguishes existing and new default value sources:

```text
FIELD_MAPPING - existing target field defaultValue, transferred through DataFieldMapping.defaultValue and MappingFieldStep.defaultValue
STATIC        - explicit static default value rule
CONFIG        - controlled configuration namespace default value rule
EXPRESSION    - whitelist expression default value rule
```

Existing `DataFieldMapping.defaultValue` remains supported in the plugin pipeline. When `MappingFieldStep.defaultValueRule` is empty but `MappingFieldStep.defaultValue` has a value, the pipeline treats it as `FIELD_MAPPING` and parses it using the existing `DataMappingRequestResolver.parseDefaultValue(...)` type rules.

### Execution Order

```mermaid
flowchart LR
    A["Condition Rule"] --> B["Read Source Value"]
    B --> C["Default Value Provider"]
    C --> D["Value Composer"]
    D --> E["valueMapping"]
    E --> F["Type Conversion Plugin"]
    F --> G["MappingPluginResult"]
```

Runtime order is also documented in `MappingPluginPipeline` class comments:

1. condition mapping
2. source value read
3. default value, explicit `DefaultValueRule` first and existing `MappingFieldStep.defaultValue` fallback
4. value compose
5. `valueMapping`
6. type conversion

### Safe Expression Rule

`SafeExpressionDefaultValueProvider` does not use Spring SpEL and does not evaluate arbitrary expressions.

Supported whitelist expressions:

```text
now('yyyy-MM-dd HH:mm:ss')
uuid()
```

Rejected example:

```text
T(java.lang.Runtime).getRuntime().exec('whoami')
```

### Compatibility Rule

Stage 3 only adds metadata and plugin extension points. Existing mappings such as `/userCode`, `/organizationList/objectId`, and `/files/fileId` continue to be resolved by `DataMappingRequestResolver` through `MappingPlanExecutor.execute(...)`.

---

## Phase 4: Default Value Strategy Providers

**Status:** Implemented

**Goal:** Complete default value provider support for existing field defaults, static rule defaults, controlled configuration defaults, and safe whitelist expressions.

### Added Files

- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/ConfigDefaultValueProvider.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/StaticDefaultValueProvider.java`

### Modified Files

- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/DefaultValueType.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/DefaultValueRule.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPluginPipeline.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/SafeExpressionDefaultValueProvider.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/resolver/DataMappingRequestResolver.java`
- `data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPluginPipelineTest.java`

### Default Value Types

```text
FIELD_MAPPING - existing target field defaultValue
STATIC        - explicit static default value rule
CONFIG        - controlled Spring Environment property under gateway.mapping.defaults.*
EXPRESSION    - whitelist expression rule, not SpEL
```

### Existing Default Compatibility

Existing `DataFieldMapping.defaultValue` is still supported through:

```text
ApiRequestField.defaultValue
  -> DataFieldMapping.defaultValue
  -> MappingFieldStep.defaultValue
  -> DefaultValueType.FIELD_MAPPING
```

`StaticDefaultValueProvider` uses `DataMappingRequestResolver.parseDefaultValue(...)` so current type parsing stays consistent for:

- `STRING`
- `NUMBER`
- `BOOLEAN`
- `BIG_DECIMAL`
- `LOCAL_DATE`
- `LOCAL_DATE_TIME`
- `ARRAY`
- array scalar types such as `ARRAY_STRING`, `ARRAY_NUMBER`

### Config Defaults

`ConfigDefaultValueProvider` only accepts simple rule keys and resolves them under:

```text
gateway.mapping.defaults.
```

Example:

```properties
gateway.mapping.defaults.sourceSystem=DATA_GATEWAY
gateway.mapping.defaults.defaultLimit=1001
```

Rule examples:

```json
{
  "defaultValueRule": {
    "type": "CONFIG",
    "key": "sourceSystem"
  }
}
```

```json
{
  "defaultValueRule": {
    "type": "CONFIG",
    "key": "defaultLimit"
  },
  "targetTypeCode": "NUMBER"
}
```

Rejected arbitrary key:

```text
spring.datasource.password
```

### Expression Defaults

`SafeExpressionDefaultValueProvider` does not use Spring SpEL. Supported expressions:

```text
now('yyyy-MM-dd HH:mm:ss')
uuid()
```

Rejected example:

```text
T(java.lang.Runtime).getRuntime().exec('whoami')
```

### Tests Added

- Existing `MappingFieldStep.defaultValue` fallback applies as `FIELD_MAPPING`
- Existing `defaultValue` parses by target type
- `CONFIG` reads only `gateway.mapping.defaults.*`
- arbitrary config keys are rejected
- `now(...)` whitelist expression is deterministic with fixed `Clock`
- `uuid()` returns a UUID string
- arbitrary SpEL-like expression is rejected

---

## Phase 5: Condition Mapping And Template Compose

**Status:** Implemented

**Goal:** Add the first built-in condition evaluator and template composer to the plugin pipeline while keeping the resolver-backed production mapping path unchanged.

### Added Files

- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/DefaultMappingConditionEvaluator.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/TemplateValueComposer.java`

### Modified Files

- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPluginPipeline.java`
- `data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPluginPipelineTest.java`

### Built-In Pipeline Defaults

The no-arg `MappingPluginPipeline` now includes:

```text
DefaultMappingConditionEvaluator
StaticDefaultValueProvider
TemplateValueComposer
```

This keeps unit-test and preview usage convenient. Spring runtime injection can still provide additional condition evaluators, default providers, composers, and type conversion plugins through the constructor.

### Condition Mapping

`DefaultMappingConditionEvaluator` supports these operators:

```text
EQ        - map when source value equals rightValue
NE        - map when source value does not equal rightValue
EMPTY     - map when source value is null, empty string, or empty list
NOT_EMPTY - map when source value is not empty
```

Example:

```json
{
  "conditionRule": {
    "leftPath": "/status",
    "operator": "EQ",
    "rightValue": "PAID"
  },
  "sourceFieldPath": "/paymentTime",
  "targetCode": "paymentTime"
}
```

When the condition does not match, the plugin result is:

```json
{
  "skipped": true,
  "skipReason": "CONDITION_NOT_MATCHED"
}
```

### Template Compose

`TemplateValueComposer` supports only `ComposeRuleType.TEMPLATE`.

Variable names are resolved from the last segment of each source slash path:

```text
/firstName                 -> firstName
/lastName                  -> lastName
/organizationList/objectId -> objectId
/files/fileId              -> fileId
```

Example:

```json
{
  "sourceFieldPaths": ["/firstName", "/lastName"],
  "targetCode": "fullName",
  "composeRule": {
    "type": "TEMPLATE",
    "template": "${firstName} ${lastName}"
  }
}
```

Array-body source values are composed by index:

```json
[
  {"firstName": "Ada", "lastName": "Lovelace"},
  {"firstName": "Alan", "lastName": "Turing"}
]
```

Output:

```json
["Ada Lovelace", "Alan Turing"]
```

### Safety Boundary

Template compose does not use SpEL and does not evaluate arbitrary expressions. It only replaces placeholders matching source variables from `sourceFieldPaths`.

Example of a non-evaluated literal:

```text
${T(java.lang.Runtime).getRuntime().exec('whoami')}
```

If this placeholder is not present in `sourceFieldPaths`, it remains literal text in the rendered template.

### Tests Added

- condition maps when `EQ` matches
- condition skips when `EQ` does not match
- condition maps when `NE` matches
- condition maps with `EMPTY` and `NOT_EMPTY`
- template compose combines multiple scalar source fields
- template compose combines array-body fields by index
- unsupported template placeholders remain literal and are not evaluated

### Compatibility Rule

Phase 5 still does not replace `MappingPlanExecutor.execute(...)`, `DataMappingRequestResolver`, or production `DataFieldMapping.valueMapping` behavior. The plugin pipeline remains an independently tested preview/extension layer.

---

## Phase 6: Type Conversion Plugins

**Status:** Implemented

**Goal:** Implement built-in deterministic type conversion plugins for date formatting, decimal scale, boolean normalization, and number parsing.

### Added Files

- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/AbstractTypeConversionPlugin.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/DateFormatTypeConversionPlugin.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/DecimalScaleTypeConversionPlugin.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/BooleanNormalizeTypeConversionPlugin.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/NumberNormalizeTypeConversionPlugin.java`

### Modified Files

- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/TypeConversionRule.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPluginPipeline.java`
- `data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPluginPipelineTest.java`

### Built-In Pipeline Defaults

The no-arg `MappingPluginPipeline` now includes these type conversion plugins:

```text
DateFormatTypeConversionPlugin
DecimalScaleTypeConversionPlugin
BooleanNormalizeTypeConversionPlugin
NumberNormalizeTypeConversionPlugin
```

Spring runtime injection can still provide additional `TypeConversionPlugin` implementations through the constructor.

### Execution Order

Type conversion remains the final plugin step:

```text
condition -> source read -> default value -> compose -> valueMapping -> typeConversion
```

This means converted values see the final candidate value after defaulting, composing, and value mapping.

### Date Format

Rule:

```json
{
  "typeConversionRule": {
    "type": "DATE_FORMAT",
    "sourcePattern": "yyyyMMdd",
    "targetPattern": "yyyy-MM-dd"
  }
}
```

Example:

```text
20260610 -> 2026-06-10
```

The plugin supports source strings parsed by `sourcePattern`, and also supports existing `LocalDate` / `LocalDateTime` values.

### Decimal Scale

Rule:

```json
{
  "typeConversionRule": {
    "type": "DECIMAL_SCALE",
    "scale": 2,
    "roundingMode": "HALF_UP"
  }
}
```

Example:

```text
12.345 -> 12.35
```

The plugin returns `BigDecimal` to preserve numeric semantics.

### Boolean Normalize

Rule:

```json
{
  "typeConversionRule": {
    "type": "BOOLEAN_NORMALIZE",
    "trueValues": ["Y", "1"],
    "falseValues": ["N", "0"]
  }
}
```

Example:

```text
Y -> true
N -> false
```

If no custom values are configured, the plugin supports common defaults:

```text
true, 1, y, yes, 是
false, 0, n, no, 否
```

Unrecognized values fail fast instead of silently converting to `false`.

### Number Normalize

Rule:

```json
{
  "typeConversionRule": {
    "type": "NUMBER_NORMALIZE",
    "numberType": "LONG"
  }
}
```

Example:

```text
"1001" -> 1001L
```

Supported `numberType` values:

```text
INTEGER / INT
LONG
DOUBLE
BIG_DECIMAL / DECIMAL
```

If `numberType` is empty, `BIG_DECIMAL` target fields default to `BigDecimal`; other numeric target fields default to `Integer`.

### Array Aggregation

All built-in type conversion plugins support array body aggregation by converting each list item independently.

Example source:

```json
[
  {"enabled": "Y", "amount": "1.234"},
  {"enabled": "N", "amount": "5.678"}
]
```

Output:

```json
{
  "enabled": [true, false],
  "amount": [1.23, 5.68]
}
```

### Compatibility Rule

Phase 6 still does not replace `MappingPlanExecutor.execute(...)`, `DataMappingRequestResolver`, or production `DataFieldMapping.valueMapping` behavior. Type conversion runs only inside the field-level plugin pipeline.

---

## Phase 7: Plugin Trace Preview

**Status:** Implemented

**Goal:** Surface field-level plugin execution results in `executeWithTrace(...)` without changing resolver-backed production mapping output.

### Modified Files

- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingTrace.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPlanExecutor.java`
- `data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPlanExecutorTest.java`

### Trace Fields

`MappingTrace` now records plugin preview details:

```text
conditionMatched
defaultApplied
composeApplied
valueMappingApplied
typeConversionApplied
sourceValue
finalValue
mapped
skipReason
errorMessage
```

### Execution Boundary

`MappingPlanExecutor.execute(...)` still delegates to `DataMappingRequestResolver` and remains the production mapping path.

`MappingPlanExecutor.executeWithTrace(...)` now does two things:

1. Produces `body` through the existing resolver-backed `execute(...)`.
2. Produces `traces` through `MappingPluginPipeline.execute(...)` for field-level explanation.

This means trace preview values can intentionally differ from the production body while the plugin pipeline is not yet wired into production mapping.

### Examples

Condition skip preview:

```json
{
  "conditionMatched": false,
  "mapped": false,
  "skipReason": "CONDITION_NOT_MATCHED",
  "finalValue": null
}
```

Template compose preview:

```json
{
  "sourceValue": "Ada",
  "finalValue": "Ada Lovelace",
  "composeApplied": true
}
```

Date conversion preview:

```json
{
  "sourceValue": "20260610",
  "finalValue": "2026-06-10",
  "typeConversionApplied": true
}
```

### Fallback Behavior

If a plugin throws an exception while tracing, the executor falls back to existing source/target trace reading and records `errorMessage`. This prevents trace preview failures from replacing the resolver-backed body result.

### Tests Added

- condition rule skip is shown in trace while resolver-backed body remains unchanged
- template compose result is shown in trace while resolver-backed body remains unchanged
- type conversion result is shown in trace while resolver-backed body remains unchanged
- existing mapped/default/valueMapping/array trace tests continue to pass

### Compatibility Rule

Phase 7 still does not replace `DataMappingRequestResolver` or production `DataFieldMapping` execution. It only makes plugin behavior observable through trace results.

---

## Phase 8: Rule Config Compile Preview

**Status:** Implemented

**Goal:** Allow field-level rule JSON to be carried by mapping configuration and compiled into `MappingFieldStep` for trace preview.

### Added Files

- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingRuleConfig.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingRuleConfigParser.java`

### Modified Files

- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/entity/mapping/FieldMapping.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPlanCompiler.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingConditionRule.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/DefaultValueRule.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/ComposeRule.java`
- `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/TypeConversionRule.java`
- `data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPlanCompilerTest.java`
- `data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingPlanExecutorTest.java`

### Carrier Field

`FieldMapping.transformExpr` is now available as a transient runtime carrier:

```java
@TableField(exist = false)
private String transformExpr;
```

This phase does not add or require a database column. It only enables DTO/runtime code to pass rule JSON into the compiler. Persisting this field requires a later migration phase.

### Supported JSON Shape

```json
{
  "sourceFieldPaths": ["/firstName", "/lastName"],
  "conditionRule": {
    "leftPath": "/status",
    "operator": "EQ",
    "rightValue": "PAID"
  },
  "defaultValueRule": {
    "type": "STATIC",
    "value": "UNKNOWN"
  },
  "composeRule": {
    "type": "TEMPLATE",
    "template": "${firstName} ${lastName}"
  },
  "typeConversionRule": {
    "type": "DATE_FORMAT",
    "sourcePattern": "yyyyMMdd",
    "targetPattern": "yyyy-MM-dd"
  }
}
```

### Parser Rules

`MappingRuleConfigParser` uses a whitelist model:

```text
pluginMappingEnabled
sourceFieldPaths
conditionRule
defaultValueRule
composeRule
typeConversionRule
```

Unknown top-level fields are rejected with `IllegalArgumentException("非法映射规则配置")`.

The parser does not evaluate expressions. Expression default values are still handled later by `SafeExpressionDefaultValueProvider`, which only supports whitelist expressions such as:

```text
now('yyyy-MM-dd HH:mm:ss')
uuid()
```

### Compiler Behavior

`MappingPlanCompiler` now reads `FieldMapping.transformExpr`, parses it, and copies supported rule metadata into `MappingFieldStep`:

```text
sourceFieldPaths
conditionRule
defaultValueRule
composeRule
typeConversionRule
```

Existing fields remain preserved:

```text
sourceFieldPath
targetCode
targetTypeCode
required
defaultValue
valueMapping
```

### Trace Preview

Rules compiled from `transformExpr` are visible through `executeWithTrace(...)`.

Example:

```json
{
  "sourceFieldPaths": ["/firstName", "/lastName"],
  "composeRule": {
    "type": "TEMPLATE",
    "template": "${firstName} ${lastName}"
  }
}
```

Resolver-backed body:

```json
{
  "fullName": "Ada"
}
```

Trace preview:

```json
{
  "composeApplied": true,
  "finalValue": "Ada Lovelace"
}
```

### Compatibility Rule

Phase 8 still does not replace production mapping output. `MappingPlanExecutor.execute(...)` remains resolver-backed. Rule JSON only affects compiled metadata and `executeWithTrace(...)` preview output.

---

## Phase 9 - Explicit Plugin Mapping Output

### Goal

Allow the plugin pipeline to produce the final mapped request body only when explicitly enabled.

Default behavior remains compatible:

```text
MappingPlanExecutor.execute(...) -> DataMappingRequestResolver
```

Explicit enabled behavior:

```text
MappingPlanExecutor.execute(...) -> MappingPluginPipeline -> MappingPluginBodyAssembler
```

### Opt-In Switch

`MappingRuleConfig` supports a plan-level switch carried by `FieldMapping.transformExpr`:

```json
{
  "pluginMappingEnabled": true,
  "sourceFieldPaths": ["/firstName", "/lastName"],
  "composeRule": {
    "type": "TEMPLATE",
    "template": "${firstName} ${lastName}"
  }
}
```

`MappingPlanCompiler` aggregates the switch across field mappings. The compiled plan is enabled when either condition is true:

- Any mapping has `"pluginMappingEnabled": true` in `transformExpr`.
- Any mapping configures `mappingMode`. Empty values are treated as `SOURCE_VALUE`.

```java
CompiledMappingPlan plan = MappingPlanCompiler.compile(mappingId, mappings);
plan.isPluginMappingEnabled(); // true after transformExpr switch or mappingMode default/explicit value
```

The migration sets existing empty `mapping_mode` values to `SOURCE_VALUE`, and the database default keeps new rows aligned. A later configuration model can move the switch to mapping-level metadata without changing executor semantics.

### Supported Output Shapes

`MappingPluginBodyAssembler` intentionally supports only the current mapping structures:

Flat object fields:

```json
{
  "objectId": 1001,
  "projectCode": "P-001"
}
```

One-level array object fields:

```json
{
  "files": [
    {
      "fileId": "f-1",
      "fileName": "license.pdf"
    }
  ]
}
```

Top-level JSON array aggregation:

```json
[
  {
    "id": 1001,
    "status": "DONE"
  },
  {
    "id": 1002,
    "status": "2"
  }
]
```

### Compatibility Boundary

The plugin output path does not implement arbitrary JSONPath, deep nested objects, nested arrays, or SpEL.

When enabled, plugin execution errors fail fast instead of silently falling back to resolver output. This keeps misconfigured plugin rules visible during rollout.

---

## Phase 10A - Basic Field Mapping Modes

### Goal

Represent the common business mapping cases without requiring users to edit JSON:

```text
SOURCE_VALUE   Read the source field value. This is the default and preserves existing behavior.
STATIC_VALUE   Always write a configured fixed value.
VALUE_MAPPING  Read the source value and apply the existing valueMapping dictionary.
ADVANCED       Reserve for transformExpr / reusable rule table behavior.
```

### Runtime Model

`FieldMapping` now carries runtime mode fields:

```text
mappingMode
staticValue
```

These fields are persisted on `sys_field_mapping` together with `transformExpr`:

```text
mapping_mode
static_value
transform_expr
```

Apply the migration in `docs/sql/2026-06-10-field-mapping-mode.sql` before deploying this code. Without the migration, MyBatis Plus will select/insert/update columns that do not exist in the database.

### Compatibility Rules

Empty `mappingMode` is compiled as `SOURCE_VALUE`, and the migration stores old empty rows as `SOURCE_VALUE`.

`SOURCE_VALUE`, `STATIC_VALUE`, `VALUE_MAPPING`, and `ADVANCED` all enable plugin output. The old resolver-backed branch is retained only as a compatibility fallback for plans that are explicitly compiled with plugin mapping disabled, such as legacy hand-built tests or empty mapping plans.

`STATIC_VALUE` enables plugin output because default-value fallback cannot express "always use this fixed value".

### Example

Static value field mapping:

```java
new FieldMapping()
    .setMappingMode(MappingModeEnum.STATIC_VALUE.getCode())
    .setStaticValue("ERP")
```

Input:

```json
{
  "sourceSystem": "CRM"
}
```

Output:

```json
{
  "sourceSystem": "ERP"
}
```

---

## Verification Commands

```bash
mvn test -pl data-gateway-server -am -Dtest=MappingPlanCompilerTest,MappingValueReaderTest,MappingTargetReaderTest,MappingPlanExecutorTest,MappingPluginPipelineTest,DataTransformFieldMappingExecutorTest -Dsurefire.failIfNoSpecifiedTests=false
```

```bash
mvn test -pl data-gateway-server -am -Dtest=DefaultApiFilterChainTest,ApiFilterImplementationArchitectureTest,ReactiveResponseResultInterceptorTest,ServerRequestLogInterceptorTest,TaskRuntimeDataProducerConsumerTest -Dsurefire.failIfNoSpecifiedTests=false
```
