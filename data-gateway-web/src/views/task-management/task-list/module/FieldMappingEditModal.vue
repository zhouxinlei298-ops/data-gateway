<template>
  <a-modal
    :visible="visible"
    width="720px"
    title="字段映射配置"
    title-align="start"
    :body-style="{ maxHeight: 'calc(80vh - 120px)', overflowY: 'auto' }"
    unmount-on-close
    @ok="handleOk"
    @cancel="emit('update:visible', false)"
  >
    <a-form :model="formModel" layout="vertical">
      <a-form-item field="mappingMode" label="取值模式" required>
        <a-radio-group v-model="formModel.mappingMode" type="button">
          <a-radio v-for="item in MAPPING_MODE_OPTIONS" :key="item.value" :value="item.value">
            {{ item.label }}
          </a-radio>
        </a-radio-group>
      </a-form-item>

      <a-form-item field="targetFieldId" label="目标字段" required>
        <a-select v-model="formModel.targetFieldId" allow-search allow-clear placeholder="请选择目标字段">
          <a-option v-for="item in targetFields" :key="item.id" :value="item.id">
            {{ getFieldLabel(item) }}
          </a-option>
        </a-select>
      </a-form-item>

      <a-form-item field="sourceFieldId" required>
        <template #label>
          <span class="rule-label">
            源字段
            <a-tooltip position="tl" v-if="formModel.mappingMode === 'STATIC_VALUE'" content="静态值模式运行时不读取源字段，但设计要求【源字段】必填，请选择一个关联源字段用于保存。">
              <icon-question-circle class="rule-help" />
            </a-tooltip>
          </span>
        </template>
        <a-select v-model="formModel.sourceFieldId" allow-search allow-clear placeholder="请选择源字段">
          <a-option v-for="item in sourceFields" :key="item.id" :value="item.id">
            {{ getFieldLabel(item) }}
          </a-option>
        </a-select>
      </a-form-item>

      <div class="mapping-rule-chain">
        <span class="chain-title">映射规则生效顺序</span>
        <div class="chain-steps">
          <template v-for="(item, index) in mappingRuleChainSteps" :key="item.label">
            <span class="chain-step">{{ item.label }}</span>
            <span v-if="index < mappingRuleChainSteps.length - 1" class="chain-arrow">-&gt;</span>
          </template>
        </div>
      </div>

      <template v-if="formModel.mappingMode === 'SOURCE_VALUE'">
        <a-form-item field="defaultRuleId">
          <template #label>
            <span class="rule-label">
              默认值规则
              <a-tooltip position="tl" content="普通字段的默认值规则仅在源字段为空或缺失时生效，不会覆盖已有源字段值。">
                <icon-question-circle class="rule-help" />
              </a-tooltip>
            </span>
          </template>
          <a-select
            v-model="formModel.defaultRuleId"
            allow-search
            allow-clear
            placeholder="不设置默认值规则"
            @change="handleDefaultRuleChange"
          >
            <a-option v-for="item in defaultRules" :key="item.id" :value="item.id">
              {{ item.ruleName }}
            </a-option>
          </a-select>
        </a-form-item>

        <template v-for="param in defaultTemplateParams" :key="`default-${param.name}`">
          <a-form-item :label="getTemplateParamLabel(param)" :required="isTemplateParamRequired(param)">
            <a-select
              v-if="param.type === 'SOURCE_FIELD_PATHS'"
              :model-value="getTemplateParamValue('default', param)"
              multiple
              allow-search
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('default', param.name, $event)"
            >
              <a-option v-for="item in sourcePathOptions" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-select
              v-else-if="param.type === 'SOURCE_FIELD_PATH'"
              :model-value="getTemplateParamValue('default', param)"
              allow-search
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('default', param.name, $event)"
            >
              <a-option v-for="item in sourcePathOptions" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-input-number
              v-else-if="param.type === 'NUMBER'"
              :model-value="getTemplateParamValue('default', param)"
              @update:model-value="setTemplateParamValue('default', param.name, $event)"
            />
            <a-select
              v-else-if="param.type === 'SELECT'"
              :model-value="getTemplateParamValue('default', param)"
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('default', param.name, $event)"
            >
              <a-option v-for="item in getTemplateParamOptions(param)" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-select
              v-else-if="param.type === 'TEXT_ARRAY'"
              :model-value="getTemplateParamValue('default', param)"
              multiple
              allow-create
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('default', param.name, $event)"
            />
            <a-input
              v-else
              :model-value="getTemplateParamValue('default', param)"
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('default', param.name, $event)"
            />
          </a-form-item>
        </template>
      </template>

      <a-form-item v-if="formModel.mappingMode === 'STATIC_VALUE'" field="staticValue" required>
        <template #label>
          <span class="rule-label">
            静态值
            <a-tooltip position="tl" content="静态值模式下该值会直接作为目标字段取值，不是源字段为空时的默认兜底；如配置类型转换，会在静态值之后执行。">
              <icon-question-circle class="rule-help" />
            </a-tooltip>
          </span>
        </template>
        <a-input v-model="formModel.staticValue" allow-clear placeholder="请输入固定取值" />
      </a-form-item>

      <a-form-item v-if="formModel.mappingMode === 'VALUE_MAPPING'" field="valueMappingId" required>
        <template #label>
          <span class="rule-label">
            值映射规则
            <a-tooltip position="tl" content="值映射规则来自【值映射管理】，用源字段值查找目标值；值映射结果会直接写入目标字段，不再叠加默认值规则或类型转换规则。">
              <icon-question-circle class="rule-help" />
            </a-tooltip>
          </span>
        </template>
        <a-select v-model="formModel.valueMappingId" allow-search allow-clear placeholder="请选择值映射规则">
          <a-option v-for="item in valueMappingOptions" :key="item.id" :value="item.id">
            {{ getValueMappingName(item) }}
          </a-option>
        </a-select>
      </a-form-item>

      <template v-if="formModel.mappingMode === 'ADVANCED'">
        <a-form-item field="conditionRuleId">
          <template #label>
            <span class="rule-label">
              条件映射规则
              <a-tooltip position="tl" content="条件映射规则用于判断本字段映射是否执行；条件不满足时跳过该目标字段写入。">
                <icon-question-circle class="rule-help" />
              </a-tooltip>
            </span>
          </template>
          <a-select
            v-model="formModel.conditionRuleId"
            allow-search
            allow-clear
            placeholder="不设置条件规则"
            @change="handleConditionRuleChange"
          >
            <a-option v-for="item in conditionRules" :key="item.id" :value="item.id">
              {{ item.ruleName }}
            </a-option>
          </a-select>
        </a-form-item>

        <template v-for="param in conditionTemplateParams" :key="`condition-${param.name}`">
          <a-form-item :label="getTemplateParamLabel(param)" :required="isTemplateParamRequired(param)">
            <a-select
              v-if="param.type === 'SOURCE_FIELD_PATHS'"
              :model-value="getTemplateParamValue('condition', param)"
              multiple
              allow-search
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('condition', param.name, $event)"
            >
              <a-option v-for="item in sourcePathOptions" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-select
              v-else-if="param.type === 'SOURCE_FIELD_PATH'"
              :model-value="getTemplateParamValue('condition', param)"
              allow-search
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('condition', param.name, $event)"
            >
              <a-option v-for="item in sourcePathOptions" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-input-number
              v-else-if="param.type === 'NUMBER'"
              :model-value="getTemplateParamValue('condition', param)"
              @update:model-value="setTemplateParamValue('condition', param.name, $event)"
            />
            <a-select
              v-else-if="param.type === 'SELECT'"
              :model-value="getTemplateParamValue('condition', param)"
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('condition', param.name, $event)"
            >
              <a-option v-for="item in getTemplateParamOptions(param)" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-select
              v-else-if="param.type === 'TEXT_ARRAY'"
              :model-value="getTemplateParamValue('condition', param)"
              multiple
              allow-create
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('condition', param.name, $event)"
            />
            <a-input
              v-else
              :model-value="getTemplateParamValue('condition', param)"
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('condition', param.name, $event)"
            />
          </a-form-item>
        </template>

        <a-form-item field="composeRuleId">
          <template #label>
            <span class="rule-label">
              字段合成规则
              <a-tooltip position="tl" content="字段合成规则用于生成高级映射的主取值，可将一个或多个源字段按模板或分隔符组合后写入目标字段。">
                <icon-question-circle class="rule-help" />
              </a-tooltip>
            </span>
          </template>
          <a-select v-model="formModel.composeRuleId" allow-search allow-clear placeholder="请选择字段合成规则">
            <a-option v-for="item in composeRules" :key="item.id" :value="item.id">
              {{ item.ruleName }}
            </a-option>
          </a-select>
        </a-form-item>

        <template v-for="param in composeTemplateParams" :key="`compose-${param.name}`">
          <a-form-item :field="param.name" :label="getTemplateParamLabel(param)" :required="isTemplateParamRequired(param)">
            <a-select
              v-if="param.type === 'SOURCE_FIELD_PATHS'"
              :model-value="getTemplateParamValue('compose', param)"
              multiple
              allow-search
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('compose', param.name, $event)"
            >
              <a-option v-for="item in sourcePathOptions" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-select
              v-else-if="param.type === 'SOURCE_FIELD_PATH'"
              :model-value="getTemplateParamValue('compose', param)"
              allow-search
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('compose', param.name, $event)"
            >
              <a-option v-for="item in sourcePathOptions" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-input-number
              v-else-if="param.type === 'NUMBER'"
              :model-value="getTemplateParamValue('compose', param)"
              @update:model-value="setTemplateParamValue('compose', param.name, $event)"
            />
            <a-input
              v-else
              :model-value="getTemplateParamValue('compose', param)"
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('compose', param.name, $event)"
            />
          </a-form-item>
        </template>

        <a-form-item field="defaultRuleId">
          <template #label>
            <span class="rule-label">
              默认值规则
              <a-tooltip position="tl" content="高级规则的默认值规则在条件通过且合成结果为空或缺失时生效，用于给高级映射结果兜底。">
                <icon-question-circle class="rule-help" />
              </a-tooltip>
            </span>
          </template>
          <a-select
            v-model="formModel.defaultRuleId"
            allow-search
            allow-clear
            placeholder="不设置默认值规则"
            @change="handleDefaultRuleChange"
          >
            <a-option v-for="item in defaultRules" :key="item.id" :value="item.id">
              {{ item.ruleName }}
            </a-option>
          </a-select>
        </a-form-item>

        <template v-for="param in defaultTemplateParams" :key="`advanced-default-${param.name}`">
          <a-form-item :label="getTemplateParamLabel(param)" :required="isTemplateParamRequired(param)">
            <a-select
              v-if="param.type === 'SOURCE_FIELD_PATHS'"
              :model-value="getTemplateParamValue('default', param)"
              multiple
              allow-search
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('default', param.name, $event)"
            >
              <a-option v-for="item in sourcePathOptions" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-select
              v-else-if="param.type === 'SOURCE_FIELD_PATH'"
              :model-value="getTemplateParamValue('default', param)"
              allow-search
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('default', param.name, $event)"
            >
              <a-option v-for="item in sourcePathOptions" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-input-number
              v-else-if="param.type === 'NUMBER'"
              :model-value="getTemplateParamValue('default', param)"
              @update:model-value="setTemplateParamValue('default', param.name, $event)"
            />
            <a-select
              v-else-if="param.type === 'SELECT'"
              :model-value="getTemplateParamValue('default', param)"
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('default', param.name, $event)"
            >
              <a-option v-for="item in getTemplateParamOptions(param)" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-select
              v-else-if="param.type === 'TEXT_ARRAY'"
              :model-value="getTemplateParamValue('default', param)"
              multiple
              allow-create
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('default', param.name, $event)"
            />
            <a-input
              v-else
              :model-value="getTemplateParamValue('default', param)"
              allow-clear
              :placeholder="getTemplateParamPlaceholder(param)"
              @update:model-value="setTemplateParamValue('default', param.name, $event)"
            />
          </a-form-item>
        </template>
      </template>

      <a-form-item v-if="supportsTypeConversion" field="typeConversionRuleId">
        <template #label>
          <span class="rule-label">
            类型转换规则
            <a-tooltip position="tl" v-if="formModel.mappingMode === 'SOURCE_VALUE'" content="普通字段的类型转换规则在源字段取值和默认值兜底后执行，仅转换值格式，不改变字段来源。">
              <icon-question-circle class="rule-help" />
            </a-tooltip>
            <a-tooltip position="tl" v-if="formModel.mappingMode === 'ADVANCED'" content="高级规则的类型转换规则在条件、合成和默认值处理之后执行，只转换最终值格式。">
              <icon-question-circle class="rule-help" />
            </a-tooltip>
          </span>
        </template>
        <a-select
          v-model="formModel.typeConversionRuleId"
          allow-clear
          allow-search
          placeholder="不转换"
          @change="handleTypeConversionRuleChange"
        >
          <a-option v-for="item in typeConversionRules" :key="item.id" :value="item.id">
            {{ item.ruleName }}
          </a-option>
        </a-select>
      </a-form-item>

      <template v-for="param in supportsTypeConversion ? typeConversionTemplateParams : []" :key="`type-conversion-${param.name}`">
        <a-form-item :label="getTemplateParamLabel(param)" :required="isTemplateParamRequired(param)">
          <a-input-number
            v-if="param.type === 'NUMBER'"
            :model-value="getTemplateParamValue('typeConversion', param)"
            @update:model-value="setTemplateParamValue('typeConversion', param.name, $event)"
          />
          <a-select
            v-else-if="param.type === 'SELECT'"
            :model-value="getTemplateParamValue('typeConversion', param)"
            allow-clear
            :placeholder="getTemplateParamPlaceholder(param)"
            @update:model-value="setTemplateParamValue('typeConversion', param.name, $event)"
          >
            <a-option v-for="item in getTemplateParamOptions(param)" :key="item.value" :value="item.value">
              {{ item.label }}
            </a-option>
          </a-select>
          <a-select
            v-else-if="param.type === 'TEXT_ARRAY'"
            :model-value="getTemplateParamValue('typeConversion', param)"
            multiple
            allow-create
            :placeholder="getTemplateParamPlaceholder(param)"
            @update:model-value="setTemplateParamValue('typeConversion', param.name, $event)"
          />
          <a-select
            v-else-if="param.type === 'SOURCE_FIELD_PATH'"
            :model-value="getTemplateParamValue('typeConversion', param)"
            allow-search
            allow-clear
            :placeholder="getTemplateParamPlaceholder(param)"
            @update:model-value="setTemplateParamValue('typeConversion', param.name, $event)"
          >
            <a-option v-for="item in sourcePathOptions" :key="item.value" :value="item.value">
              {{ item.label }}
            </a-option>
          </a-select>
          <a-input
            v-else
            :model-value="getTemplateParamValue('typeConversion', param)"
            allow-clear
            :placeholder="getTemplateParamPlaceholder(param)"
            @update:model-value="setTemplateParamValue('typeConversion', param.name, $event)"
          />
        </a-form-item>
      </template>
    </a-form>
  </a-modal>
</template>

<script setup lang="ts">
  import { Message } from '@arco-design/web-vue';
  import { computed, reactive, watch } from 'vue';
  import { MappingRuleVO } from '@/api/mapping-rule';
  import {
    getTemplateParamDisplayLabel,
    getTemplateParamDisplayPlaceholder,
    parseTemplateParams,
    TemplateParam,
  } from '@/views/system-management/mapping-rule-management/utils';
  import {
    buildAdvancedTransformExpr,
    FieldMappingRow,
    FieldOption,
    getFieldName,
    getFieldPath,
    getValueMappingName,
    MappingMode,
    MAPPING_MODE_OPTIONS,
    parseTransformExpr,
    ValueMappingOption,
  } from './fieldMappingUtils';

  const props = defineProps<{
    visible: boolean;
    modelValue?: FieldMappingRow | null;
    sourceFields: FieldOption[];
    targetFields: FieldOption[];
    valueMappingOptions: ValueMappingOption[];
    defaultRules: MappingRuleVO[];
    conditionRules: MappingRuleVO[];
    composeRules: MappingRuleVO[];
    typeConversionRules: MappingRuleVO[];
  }>();

  const emit = defineEmits<{
    (event: 'update:visible', value: boolean): void;
    (event: 'save', value: FieldMappingRow): void;
  }>();

  type RuleParamScope = 'default' | 'condition' | 'compose' | 'typeConversion';

  interface MappingRuleChainStep {
    label: string;
  }

  const formModel = reactive<
    FieldMappingRow & {
      defaultRuleParams: Record<string, any>;
      conditionRuleParams: Record<string, any>;
      composeRuleParams: Record<string, any>;
      typeConversionParams: Record<string, any>;
    }
  >({
    mappingMode: 'SOURCE_VALUE',
    separator: '',
    sourceFieldPaths: [],
    defaultRuleParams: {},
    conditionRuleParams: {},
    composeRuleParams: {},
    typeConversionParams: {},
  });

  const selectedDefaultRule = computed(() => props.defaultRules.find((item) => String(item.id) === String(formModel.defaultRuleId)));

  const selectedConditionRule = computed(() => props.conditionRules.find((item) => String(item.id) === String(formModel.conditionRuleId)));

  const selectedComposeRule = computed(() => props.composeRules.find((item) => String(item.id) === String(formModel.composeRuleId)));

  const selectedTypeConversionRule = computed(() =>
    props.typeConversionRules.find((item) => String(item.id) === String(formModel.typeConversionRuleId)),
  );

  const defaultTemplateParams = computed(() => parseRuleTemplateParams(selectedDefaultRule.value?.templateParams));

  const conditionTemplateParams = computed(() => parseRuleTemplateParams(selectedConditionRule.value?.templateParams));

  const composeTemplateParams = computed(() => parseRuleTemplateParams(selectedComposeRule.value?.templateParams));

  const typeConversionTemplateParams = computed(() => parseRuleTemplateParams(selectedTypeConversionRule.value?.templateParams));

  const supportsDefaultRule = computed(() => formModel.mappingMode === 'SOURCE_VALUE' || formModel.mappingMode === 'ADVANCED');

  const supportsTypeConversion = computed(() => formModel.mappingMode !== 'VALUE_MAPPING');

  const mappingRuleChainSteps = computed<MappingRuleChainStep[]>(() => {
    const chainMap: Record<MappingMode, MappingRuleChainStep[]> = {
      SOURCE_VALUE: [
        { label: '源字段取值' },
        { label: '默认值规则' },
        { label: '类型转换规则' },
        { label: '写入目标字段' },
      ],
      STATIC_VALUE: [
        { label: '静态值' },
        { label: '类型转换规则' },
        { label: '写入目标字段' },
      ],
      VALUE_MAPPING: [
        { label: '源字段取值' },
        { label: '值映射规则' },
        { label: '写入目标字段' },
      ],
      ADVANCED: [
        { label: '条件映射规则' },
        { label: '字段合成规则' },
        { label: '默认值规则' },
        { label: '类型转换规则' },
        { label: '写入目标字段' },
      ],
    };
    return chainMap[formModel.mappingMode || 'SOURCE_VALUE'];
  });

  const sourcePathOptions = computed(() => {
    return props.sourceFields
      .map((item) => {
        const path = getFieldPath(item);
        return {
          label: `${getFieldName(item)} ${path}`,
          value: path,
        };
      })
      .filter((item) => item.value);
  });

  const selectedSourceFieldPath = computed(() => {
    const sourceField = props.sourceFields.find((item) => String(item.id) === String(formModel.sourceFieldId));
    return getFieldPath(sourceField);
  });

  function getFieldLabel(field?: FieldOption) {
    const name = getFieldName(field);
    const path = getFieldPath(field);
    return path ? `${name} ${path}` : name;
  }

  function parseRuleTemplateParams(value?: string) {
    try {
      return parseTemplateParams(value);
    } catch {
      return [];
    }
  }

  function resetForm(row?: FieldMappingRow | null) {
    const config = parseTransformExpr(row?.transformExpr);
    const defaultValueRule = (config as any).defaultValueRule || {};
    const conditionRule = (config as any).conditionRule || {};
    const composeRule = (config as any).composeRule || {};
    const typeConversionRule = (config as any).typeConversionRule || {};

    Object.assign(formModel, {
      id: row?.id,
      localId: row?.localId,
      sourceFieldId: row?.sourceFieldId,
      sourceFieldCode: row?.sourceFieldCode,
      sourceFieldName: row?.sourceFieldName,
      targetFieldId: row?.targetFieldId,
      targetFieldCode: row?.targetFieldCode,
      targetFieldName: row?.targetFieldName,
      mappingMode: row?.mappingMode || 'SOURCE_VALUE',
      staticValue: row?.staticValue,
      valueMappingId: row?.valueMappingId,
      valueMapping: row?.valueMapping,
      defaultRuleId: row?.defaultRuleId,
      conditionRuleId: row?.conditionRuleId,
      composeRuleId: row?.composeRuleId,
      typeConversionRuleId: row?.typeConversionRuleId,
      transformExpr: row?.transformExpr,
      sourceFieldPaths: row?.sourceFieldPaths || composeRule.sourceFieldPaths || [],
      separator: row?.separator ?? composeRule.separator ?? '',
      defaultRuleParams: row?.defaultRuleParams || defaultValueRule,
      conditionRuleParams: row?.conditionRuleParams || conditionRule,
      composeRuleParams: row?.composeRuleParams || composeRule,
      typeConversionParams: row?.typeConversionParams || typeConversionRule,
    });

    applyCurrentSourceDefaults('default', defaultTemplateParams.value);
    applyCurrentSourceDefaults('condition', conditionTemplateParams.value);
  }

  function normalizeFormByMode() {
    if (formModel.mappingMode === 'SOURCE_VALUE') {
      formModel.staticValue = undefined;
      formModel.valueMappingId = undefined;
      formModel.conditionRuleId = undefined;
      formModel.conditionRuleParams = {};
      formModel.composeRuleId = undefined;
      formModel.composeRuleParams = {};
      formModel.sourceFieldPaths = [];
      formModel.separator = '';
    }

    if (formModel.mappingMode === 'STATIC_VALUE') {
      formModel.valueMappingId = undefined;
      formModel.defaultRuleId = undefined;
      formModel.defaultRuleParams = {};
      formModel.conditionRuleId = undefined;
      formModel.conditionRuleParams = {};
      formModel.composeRuleId = undefined;
      formModel.composeRuleParams = {};
      formModel.sourceFieldPaths = [];
      formModel.separator = '';
    }

    if (formModel.mappingMode === 'VALUE_MAPPING') {
      formModel.staticValue = undefined;
      formModel.defaultRuleId = undefined;
      formModel.defaultRuleParams = {};
      formModel.conditionRuleId = undefined;
      formModel.conditionRuleParams = {};
      formModel.composeRuleId = undefined;
      formModel.composeRuleParams = {};
      formModel.sourceFieldPaths = [];
      formModel.separator = '';
      formModel.typeConversionRuleId = undefined;
      formModel.typeConversionParams = {};
    }

    if (formModel.mappingMode === 'ADVANCED') {
      formModel.staticValue = undefined;
      formModel.valueMappingId = undefined;
    }
  }

  function getTemplateParamModel(scope: RuleParamScope) {
    if (scope === 'default') {
      return formModel.defaultRuleParams;
    }
    if (scope === 'condition') {
      return formModel.conditionRuleParams;
    }
    if (scope === 'compose') {
      return formModel.composeRuleParams;
    }
    return formModel.typeConversionParams;
  }

  function getTemplateParamValue(scope: RuleParamScope, param: TemplateParam) {
    if (param.name === 'sourceFieldPaths') {
      return formModel.sourceFieldPaths;
    }
    if (param.name === 'separator') {
      return formModel.separator;
    }
    const value = getTemplateParamModel(scope)[param.name];
    if ((value === undefined || value === null || value === '') && param.defaultStrategy === 'CURRENT_SOURCE_FIELD') {
      return selectedSourceFieldPath.value;
    }
    return value;
  }

  function setTemplateParamValue(scope: RuleParamScope, name: string, value: unknown) {
    if (name === 'sourceFieldPaths') {
      formModel.sourceFieldPaths = Array.isArray(value) ? (value as string[]) : [];
      return;
    }
    if (name === 'separator') {
      formModel.separator = value === undefined || value === null ? '' : String(value);
      return;
    }
    getTemplateParamModel(scope)[name] = value;
  }

  function getTemplateParamPlaceholder(param: TemplateParam) {
    return getTemplateParamDisplayPlaceholder(param);
  }

  function getTemplateParamLabel(param: TemplateParam) {
    return getTemplateParamDisplayLabel(param);
  }

  function getTemplateParamOptions(param: TemplateParam) {
    return param.options || [];
  }

  function isEmptyValue(value: unknown) {
    if (Array.isArray(value)) {
      return value.length === 0;
    }
    if (typeof value === 'string') {
      return value.trim() === '';
    }
    return value === undefined || value === null;
  }

  function isTemplateParamRequired(param: TemplateParam) {
    return Boolean(param.required);
  }

  function applyRuleDefaultValues(scope: RuleParamScope, params: TemplateParam[]) {
    const model = getTemplateParamModel(scope);
    Object.keys(model).forEach((key) => {
      delete model[key];
    });
    params.forEach((param) => {
      if (param.defaultStrategy === 'CURRENT_SOURCE_FIELD') {
        model[param.name] = selectedSourceFieldPath.value;
      } else if (param.defaultValue !== undefined) {
        model[param.name] = param.defaultValue;
      }
    });
  }

  function applyCurrentSourceDefaults(scope: RuleParamScope, params: TemplateParam[]) {
    const model = getTemplateParamModel(scope);
    params.forEach((param) => {
      if (param.defaultStrategy === 'CURRENT_SOURCE_FIELD' && !model[param.name]) {
        model[param.name] = selectedSourceFieldPath.value;
      }
    });
  }

  function findMissingTemplateParam(scope: RuleParamScope, params: TemplateParam[]) {
    return params.find((param) => param.required && isEmptyValue(getTemplateParamValue(scope, param)));
  }

  function warnMissingRuleParam(ruleName: string, param?: TemplateParam) {
    if (!param) {
      return false;
    }
        Message.warning(`请填写${ruleName}参数：${getTemplateParamLabel(param)}`);
    return true;
  }

  function validateForm() {
    if (isEmptyValue(formModel.mappingMode)) {
      Message.warning('请选择取值模式');
      return false;
    }
    if (isEmptyValue(formModel.targetFieldId)) {
      Message.warning('请选择目标字段');
      return false;
    }
    if (isEmptyValue(formModel.sourceFieldId)) {
      Message.warning('请选择源字段');
      return false;
    }
    if (formModel.mappingMode === 'STATIC_VALUE' && isEmptyValue(formModel.staticValue)) {
      Message.warning('请输入静态值');
      return false;
    }
    if (formModel.mappingMode === 'VALUE_MAPPING' && isEmptyValue(formModel.valueMappingId)) {
      Message.warning('请选择值映射规则');
      return false;
    }
    if (supportsDefaultRule.value && formModel.defaultRuleId && warnMissingRuleParam('默认值规则', findMissingTemplateParam('default', defaultTemplateParams.value))) {
      return false;
    }
    if (formModel.mappingMode === 'ADVANCED' && formModel.conditionRuleId && warnMissingRuleParam('条件映射规则', findMissingTemplateParam('condition', conditionTemplateParams.value))) {
      return false;
    }
    if (formModel.mappingMode === 'ADVANCED' && formModel.composeRuleId && warnMissingRuleParam('字段合成规则', findMissingTemplateParam('compose', composeTemplateParams.value))) {
      return false;
    }
    if (supportsTypeConversion.value && formModel.typeConversionRuleId && warnMissingRuleParam('类型转换规则', findMissingTemplateParam('typeConversion', typeConversionTemplateParams.value))) {
      return false;
    }
    return true;
  }

  function buildRuleParams(scope: RuleParamScope, params: TemplateParam[]) {
    const values: Record<string, unknown> = {};
    params.forEach((param) => {
      values[param.name] = getTemplateParamValue(scope, param);
    });
    return values;
  }

  function buildDefaultRuleParams() {
    if (!supportsDefaultRule.value || !formModel.defaultRuleId) {
      return undefined;
    }
    return buildRuleParams('default', defaultTemplateParams.value);
  }

  function buildConditionRuleParams() {
    if (formModel.mappingMode !== 'ADVANCED' || !formModel.conditionRuleId) {
      return undefined;
    }
    return buildRuleParams('condition', conditionTemplateParams.value);
  }

  function buildComposeRuleParams() {
    if (formModel.mappingMode !== 'ADVANCED' || !formModel.composeRuleId) {
      return undefined;
    }
    return buildRuleParams('compose', composeTemplateParams.value);
  }

  function buildTypeConversionRuleParams() {
    if (!supportsTypeConversion.value || !formModel.typeConversionRuleId) {
      return undefined;
    }
    return buildRuleParams('typeConversion', typeConversionTemplateParams.value);
  }

  function buildCurrentTransformExpr() {
    return buildAdvancedTransformExpr({
      defaultValueRule: buildDefaultRuleParams(),
      conditionRule: buildConditionRuleParams(),
      composeRule: buildComposeRuleParams(),
      typeConversionRule: buildTypeConversionRuleParams(),
    });
  }

  function handleDefaultRuleChange() {
    applyRuleDefaultValues('default', defaultTemplateParams.value);
  }

  function handleConditionRuleChange() {
    applyRuleDefaultValues('condition', conditionTemplateParams.value);
  }

  function handleTypeConversionRuleChange() {
    applyRuleDefaultValues('typeConversion', typeConversionTemplateParams.value);
  }

  function handleOk() {
    normalizeFormByMode();

    if (!validateForm()) {
      return;
    }

    const payload: FieldMappingRow = {
      ...formModel,
    };

    if (!supportsDefaultRule.value) {
      payload.defaultRuleId = undefined;
    }
    if (payload.mappingMode !== 'ADVANCED') {
      payload.conditionRuleId = undefined;
      payload.composeRuleId = undefined;
    }
    if (!supportsTypeConversion.value) {
      payload.typeConversionRuleId = undefined;
    }
    payload.transformExpr = buildCurrentTransformExpr();

    emit('save', payload);
    emit('update:visible', false);
  }

  watch(
    () => props.visible,
    (visible) => {
      if (visible) {
        resetForm(props.modelValue);
      }
    },
  );

  watch(
    () => formModel.mappingMode,
    () => {
      normalizeFormByMode();
    },
  );

  watch(
    () => formModel.sourceFieldId,
    () => {
      applyCurrentSourceDefaults('default', defaultTemplateParams.value);
      applyCurrentSourceDefaults('condition', conditionTemplateParams.value);
    },
  );
</script>

<style scoped lang="less">
  .mapping-rule-chain {
    padding: 8px 10px;
    margin-bottom: 12px;
    color: var(--color-text-2);
    background: var(--color-fill-2);
    border: 1px solid var(--color-border-2);
    border-radius: 4px;
  }

  .chain-title {
    display: block;
    margin-bottom: 6px;
    color: var(--color-text-1);
    font-weight: 500;
  }

  .chain-steps {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 6px;
  }

  .chain-step {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    white-space: nowrap;
  }

  .chain-arrow {
    color: var(--color-text-4);
  }

  .rule-label {
    display: inline-flex;
    align-items: center;
    gap: 4px;
  }

  .rule-help {
    color: var(--color-text-3);
    cursor: help;
  }
</style>
