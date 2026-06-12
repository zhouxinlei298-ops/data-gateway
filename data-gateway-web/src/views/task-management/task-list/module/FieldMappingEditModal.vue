<template>
  <a-modal
    :visible="visible"
    width="720px"
    title="字段映射配置"
    title-align="start"
    unmount-on-close
    @ok="handleOk"
    @cancel="emit('update:visible', false)"
  >
    <a-form :model="formModel" layout="vertical">
      <a-form-item field="mappingMode" label="取值模式">
        <a-radio-group v-model="formModel.mappingMode" type="button">
          <a-radio v-for="item in MAPPING_MODE_OPTIONS" :key="item.value" :value="item.value">
            {{ item.label }}
          </a-radio>
        </a-radio-group>
      </a-form-item>

      <a-form-item field="targetFieldId" label="目标字段">
        <a-select v-model="formModel.targetFieldId" allow-search allow-clear placeholder="请选择目标字段">
          <a-option v-for="item in targetFields" :key="item.id" :value="item.id">
            {{ getFieldLabel(item) }}
          </a-option>
        </a-select>
      </a-form-item>

      <a-form-item field="sourceFieldId" label="源字段">
        <a-select v-model="formModel.sourceFieldId" allow-search allow-clear placeholder="请选择源字段">
          <a-option v-for="item in sourceFields" :key="item.id" :value="item.id">
            {{ getFieldLabel(item) }}
          </a-option>
        </a-select>
      </a-form-item>

      <a-form-item v-if="formModel.mappingMode === 'STATIC_VALUE'" field="staticValue" label="静态值">
        <a-input v-model="formModel.staticValue" allow-clear placeholder="请输入固定取值" />
      </a-form-item>

      <a-form-item v-if="formModel.mappingMode === 'VALUE_MAPPING'" field="valueMappingId" label="值映射规则">
        <a-select v-model="formModel.valueMappingId" allow-search allow-clear placeholder="请选择值映射规则">
          <a-option v-for="item in valueMappingOptions" :key="item.id" :value="item.id">
            {{ getValueMappingName(item) }}
          </a-option>
        </a-select>
      </a-form-item>

      <template v-if="formModel.mappingMode === 'ADVANCED'">
        <a-form-item field="composeRuleId" label="字段合成规则">
          <a-select v-model="formModel.composeRuleId" allow-search allow-clear placeholder="请选择字段合成规则">
            <a-option v-for="item in composeRules" :key="item.id" :value="item.id">
              {{ item.ruleName }}
            </a-option>
          </a-select>
        </a-form-item>

        <template v-for="param in composeTemplateParams" :key="param.name">
          <a-form-item :field="param.name" :label="param.label">
            <a-select
              v-if="param.type === 'SOURCE_FIELD_PATHS'"
              v-model="formModel.sourceFieldPaths"
              multiple
              allow-search
              allow-clear
              placeholder="请选择需要拼接的源字段"
            >
              <a-option v-for="item in sourcePathOptions" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-select
              v-else-if="param.type === 'SOURCE_FIELD_PATH'"
              v-model="formModel.typeConversionParams[param.name]"
              allow-search
              allow-clear
              placeholder="请选择源字段"
            >
              <a-option v-for="item in sourcePathOptions" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-input-number v-else-if="param.type === 'NUMBER'" v-model="formModel.typeConversionParams[param.name]" />
            <a-input v-else-if="param.name === 'separator'" v-model="formModel.separator" allow-clear placeholder="例如 .、-、/、空格" />
            <a-input v-else v-model="formModel.typeConversionParams[param.name]" allow-clear />
          </a-form-item>
        </template>
      </template>

      <a-form-item field="typeConversionRuleId" label="类型转换规则">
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

      <template v-for="param in typeConversionTemplateParams" :key="param.name">
        <a-form-item :label="param.label">
          <a-input-number v-if="param.type === 'NUMBER'" v-model="formModel.typeConversionParams[param.name]" />
          <a-select
            v-else-if="param.type === 'SELECT'"
            v-model="formModel.typeConversionParams[param.name]"
            allow-clear
            :placeholder="getTemplateParamPlaceholder(param)"
          >
            <a-option v-for="item in getTemplateParamOptions(param)" :key="item.value" :value="item.value">
              {{ item.label }}
            </a-option>
          </a-select>
          <a-select
            v-else-if="param.type === 'TEXT_ARRAY'"
            v-model="formModel.typeConversionParams[param.name]"
            multiple
            allow-create
            :placeholder="getTemplateParamPlaceholder(param)"
          />
          <a-input
            v-else
            v-model="formModel.typeConversionParams[param.name]"
            allow-clear
            :placeholder="getTemplateParamPlaceholder(param)"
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
  import { parseTemplateParams, TemplateParam } from '@/views/system-management/mapping-rule-management/utils';
  import {
    buildAdvancedTransformExpr,
    FieldMappingRow,
    FieldOption,
    getFieldName,
    getFieldPath,
    getValueMappingName,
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
    composeRules: MappingRuleVO[];
    typeConversionRules: MappingRuleVO[];
  }>();

  const emit = defineEmits<{
    (event: 'update:visible', value: boolean): void;
    (event: 'save', value: FieldMappingRow): void;
  }>();

  const formModel = reactive<FieldMappingRow & { typeConversionParams: Record<string, any> }>({
    mappingMode: 'SOURCE_VALUE',
    separator: '',
    sourceFieldPaths: [],
    typeConversionParams: {},
  });

  const defaultComposeRule = computed(() => props.composeRules.find((item) => item.ruleCode === 'COMPOSE_SEPARATOR_VALUE'));

  const selectedComposeRule = computed(() => props.composeRules.find((item) => String(item.id) === String(formModel.composeRuleId)));

  const selectedTypeConversionRule = computed(() =>
    props.typeConversionRules.find((item) => String(item.id) === String(formModel.typeConversionRuleId)),
  );

  const composeTemplateParams = computed(() => parseRuleTemplateParams(selectedComposeRule.value?.templateParams));

  const typeConversionTemplateParams = computed(() => parseRuleTemplateParams(selectedTypeConversionRule.value?.templateParams));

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
      composeRuleId: row?.composeRuleId || defaultComposeRule.value?.id,
      typeConversionRuleId: row?.typeConversionRuleId,
      transformExpr: row?.transformExpr,
      sourceFieldPaths: row?.sourceFieldPaths || composeRule.sourceFieldPaths || [],
      separator: row?.separator ?? composeRule.separator ?? '',
      typeConversionParams: row?.typeConversionParams || typeConversionRule,
    });
  }

  function normalizeFormByMode() {
    if (formModel.mappingMode === 'SOURCE_VALUE') {
      formModel.staticValue = undefined;
      formModel.valueMappingId = undefined;
      formModel.composeRuleId = undefined;
      formModel.sourceFieldPaths = [];
      formModel.separator = '';
    }

    if (formModel.mappingMode === 'STATIC_VALUE') {
      formModel.valueMappingId = undefined;
      formModel.composeRuleId = undefined;
      formModel.sourceFieldPaths = [];
      formModel.separator = '';
    }

    if (formModel.mappingMode === 'VALUE_MAPPING') {
      formModel.staticValue = undefined;
      formModel.composeRuleId = undefined;
      formModel.sourceFieldPaths = [];
      formModel.separator = '';
    }

    if (formModel.mappingMode === 'ADVANCED') {
      formModel.staticValue = undefined;
      formModel.valueMappingId = undefined;
      formModel.composeRuleId = formModel.composeRuleId || defaultComposeRule.value?.id;
    }
  }

  function getTemplateParamValue(param: TemplateParam) {
    if (param.name === 'sourceFieldPaths') {
      return formModel.sourceFieldPaths;
    }
    if (param.name === 'separator') {
      return formModel.separator;
    }
    return formModel.typeConversionParams[param.name];
  }

  function getTemplateParamPlaceholder(param: TemplateParam) {
    return param.placeholder || `请输入${param.label}`;
  }

  function getTemplateParamOptions(param: TemplateParam) {
    return param.options || [];
  }

  function validateTemplateParams(params: TemplateParam[]) {
    return params.every((param) => {
      if (!param.required) {
        return true;
      }

      const value = getTemplateParamValue(param);
      if (Array.isArray(value)) {
        return value.length > 0;
      }
      return value !== undefined && value !== null && value !== '';
    });
  }

  function validateForm() {
    if (!formModel.targetFieldId) {
      Message.warning('请选择目标字段');
      return false;
    }
    if (!formModel.sourceFieldId) {
      Message.warning('请选择源字段');
      return false;
    }
    if (formModel.mappingMode === 'STATIC_VALUE' && !formModel.staticValue) {
      Message.warning('请输入静态值');
      return false;
    }
    if (formModel.mappingMode === 'VALUE_MAPPING' && !formModel.valueMappingId) {
      Message.warning('请选择值映射规则');
      return false;
    }
    if (formModel.mappingMode === 'ADVANCED' && formModel.composeRuleId && !validateTemplateParams(composeTemplateParams.value)) {
      Message.warning('请完整填写字段合成规则参数');
      return false;
    }
    if (formModel.typeConversionRuleId && !validateTemplateParams(typeConversionTemplateParams.value)) {
      Message.warning('请完整填写类型转换规则参数');
      return false;
    }
    return true;
  }

  function buildComposeRuleParams() {
    if (formModel.mappingMode !== 'ADVANCED' || !formModel.composeRuleId) {
      return undefined;
    }

    const params: Record<string, unknown> = {};
    composeTemplateParams.value.forEach((param) => {
      params[param.name] = getTemplateParamValue(param);
    });
    return params;
  }

  function buildTypeConversionRuleParams() {
    if (!formModel.typeConversionRuleId) {
      return undefined;
    }
    return {
      ...(formModel.typeConversionParams || {}),
    };
  }

  function buildCurrentTransformExpr() {
    return buildAdvancedTransformExpr({
      composeRule: buildComposeRuleParams(),
      typeConversionRule: buildTypeConversionRuleParams(),
    });
  }

  function handleTypeConversionRuleChange() {
    formModel.typeConversionParams = {};
    typeConversionTemplateParams.value.forEach((param) => {
      if (param.defaultValue !== undefined) {
        formModel.typeConversionParams[param.name] = param.defaultValue;
      }
    });
  }

  function handleOk() {
    normalizeFormByMode();

    if (!validateForm()) {
      return;
    }

    const payload: FieldMappingRow = {
      ...formModel,
    };

    if (payload.mappingMode !== 'ADVANCED') {
      payload.composeRuleId = undefined;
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
</script>
