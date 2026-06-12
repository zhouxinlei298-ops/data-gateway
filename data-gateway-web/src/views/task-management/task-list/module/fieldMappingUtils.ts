export type MappingMode = 'SOURCE_VALUE' | 'STATIC_VALUE' | 'VALUE_MAPPING' | 'ADVANCED';

export interface FieldOption {
  id: number | string;
  fieldName?: string;
  fieldCode?: string;
  fieldPath?: string;
  paramPath?: string;
  paramCode?: string;
  label?: string;
}

export interface FieldMappingRow {
  id?: number | string;
  localId?: string;
  sourceFieldId?: number | string;
  sourceFieldCode?: string;
  sourceFieldName?: string;
  targetFieldId?: number | string;
  targetFieldCode?: string;
  targetFieldName?: string;
  mappingMode?: MappingMode;
  staticValue?: string;
  defaultValue?: string;
  valueMappingId?: number | string;
  valueMapping?: Record<string, string>;
  conditionRuleId?: number | string;
  defaultRuleId?: number | string;
  composeRuleId?: number | string;
  typeConversionRuleId?: number | string;
  transformExpr?: string;
  defaultRuleParams?: Record<string, unknown>;
  conditionRuleParams?: Record<string, unknown>;
  composeRuleParams?: Record<string, unknown>;
  typeConversionParams?: Record<string, unknown>;
  mappingModeName?: string;
  composeDescription?: string;
  sourceFieldPaths?: string[];
  separator?: string;
  [key: string]: unknown;
}

export interface ValueMappingOption {
  id: number | string;
  ruleName?: string;
  mappingName?: string;
  name?: string;
  mappingCode?: string;
  ruleCode?: string;
}

export interface TaskFieldMappingSubmitModel {
  requestTransform?: boolean;
  requestFieldMappingList?: FieldMappingRow[];
  requestShouldReEncrypt?: boolean | string;
  responseTransform?: boolean;
  responseFieldMappingList?: FieldMappingRow[];
  responseShouldReEncrypt?: boolean | string;
  [key: string]: unknown;
}

export interface SubmitValidationResult {
  valid: boolean;
  message?: string;
}

export const MAPPING_MODE_OPTIONS: Array<{ label: string; value: MappingMode }> = [
  { label: '普通字段', value: 'SOURCE_VALUE' },
  { label: '静态值', value: 'STATIC_VALUE' },
  { label: '值映射', value: 'VALUE_MAPPING' },
  { label: '高级规则', value: 'ADVANCED' },
];

const FRONTEND_ONLY_KEYS = [
  'localId',
  'mappingModeName',
  'sourceFieldCode',
  'sourceFieldName',
  'targetFieldCode',
  'targetFieldName',
  'composeDescription',
  'sourceFieldPaths',
  'separator',
  'defaultRuleParams',
  'conditionRuleParams',
  'composeRuleParams',
  'typeConversionParams',
  'ruleConfig',
  'valueMapping',
];

export function createLocalId() {
  return `fm_${Date.now()}_${Math.random().toString(16).slice(2)}`;
}

export function getFieldPath(field?: FieldOption) {
  return field?.fieldPath || field?.paramPath || '';
}

export function getFieldName(field?: FieldOption) {
  return field?.fieldName || field?.fieldCode || field?.paramCode || field?.label || '';
}

export function getFieldCode(field?: FieldOption) {
  return field?.fieldCode || field?.paramCode || '';
}

export function getValueMappingName(option?: ValueMappingOption) {
  return option?.ruleName || option?.mappingName || option?.name || option?.mappingCode || option?.ruleCode || '';
}

export function getMappingModeName(mappingMode?: string) {
  return MAPPING_MODE_OPTIONS.find((item) => item.value === mappingMode)?.label || '普通字段';
}

export function parseTransformExpr(transformExpr?: string) {
  if (!transformExpr) {
    return {};
  }
  try {
    return JSON.parse(transformExpr);
  } catch {
    return {};
  }
}

export function buildComposeTransformExpr(sourceFieldPaths: string[], separator: string) {
  return JSON.stringify({
    composeRule: {
      sourceFieldPaths,
      separator,
    },
  });
}

export function buildAdvancedTransformExpr(params: {
  defaultValueRule?: Record<string, unknown>;
  conditionRule?: Record<string, unknown>;
  composeRule?: Record<string, unknown>;
  typeConversionRule?: Record<string, unknown>;
}) {
  const config: Record<string, unknown> = {};

  if (params.defaultValueRule && Object.keys(params.defaultValueRule).length > 0) {
    config.defaultValueRule = params.defaultValueRule;
  }

  if (params.conditionRule && Object.keys(params.conditionRule).length > 0) {
    config.conditionRule = params.conditionRule;
  }

  if (params.composeRule && Object.keys(params.composeRule).length > 0) {
    config.composeRule = params.composeRule;
  }

  if (params.typeConversionRule && Object.keys(params.typeConversionRule).length > 0) {
    config.typeConversionRule = params.typeConversionRule;
  }

  return Object.keys(config).length > 0 ? JSON.stringify(config) : undefined;
}

export function normalizeFieldMapping(row: FieldMappingRow, sourceFields: FieldOption[], targetFields: FieldOption[]) {
  const config = parseTransformExpr(row.transformExpr);
  const defaultValueRule = (config as any).defaultValueRule || {};
  const conditionRule = (config as any).conditionRule || {};
  const composeRule = (config as any).composeRule || {};
  const typeConversionRule = (config as any).typeConversionRule || {};
  const sourceField = sourceFields.find((item) => String(item.id) === String(row.sourceFieldId));
  const targetField = targetFields.find((item) => String(item.id) === String(row.targetFieldId));
  const mappingMode = row.mappingMode || 'SOURCE_VALUE';
  const sourceFieldPaths = row.sourceFieldPaths || composeRule.sourceFieldPaths || [];
  const separator = row.separator ?? composeRule.separator ?? '';

  return {
    ...row,
    localId: row.localId || createLocalId(),
    mappingMode,
    mappingModeName: getMappingModeName(mappingMode),
    sourceFieldCode: row.sourceFieldCode || getFieldCode(sourceField),
    sourceFieldName: row.sourceFieldName || getFieldName(sourceField),
    targetFieldCode: row.targetFieldCode || getFieldCode(targetField),
    targetFieldName: row.targetFieldName || getFieldName(targetField),
    sourceFieldPaths,
    separator,
    defaultRuleParams: row.defaultRuleParams || defaultValueRule,
    conditionRuleParams: row.conditionRuleParams || conditionRule,
    composeRuleParams: row.composeRuleParams || composeRule,
    typeConversionParams: row.typeConversionParams || typeConversionRule,
    composeDescription: getComposeDescription(mappingMode, sourceFieldPaths, separator, row.staticValue, row.valueMappingId),
  };
}

export function cleanFieldMappingForSubmit(row: FieldMappingRow) {
  const payload: FieldMappingRow = { ...row };

  FRONTEND_ONLY_KEYS.forEach((key) => {
    delete payload[key];
  });

  payload.mappingMode = payload.mappingMode || 'SOURCE_VALUE';

  if (payload.mappingMode === 'SOURCE_VALUE') {
    delete payload.staticValue;
    delete payload.defaultValue;
    delete payload.valueMappingId;
    delete payload.conditionRuleId;
    delete payload.composeRuleId;
    if (!payload.defaultRuleId && !payload.typeConversionRuleId) {
      delete payload.transformExpr;
    }
  }

  if (payload.mappingMode === 'STATIC_VALUE') {
    delete payload.valueMappingId;
    delete payload.defaultValue;
    delete payload.defaultRuleId;
    delete payload.conditionRuleId;
    delete payload.composeRuleId;
    if (!payload.typeConversionRuleId) {
      delete payload.transformExpr;
    }
  }

  if (payload.mappingMode === 'VALUE_MAPPING') {
    delete payload.staticValue;
    delete payload.defaultValue;
    delete payload.defaultRuleId;
    delete payload.conditionRuleId;
    delete payload.composeRuleId;
    delete payload.typeConversionRuleId;
    delete payload.transformExpr;
  }

  if (payload.mappingMode === 'ADVANCED') {
    delete payload.staticValue;
    delete payload.valueMappingId;
  }

  return payload;
}

export function buildTaskSubmitData<T extends TaskFieldMappingSubmitModel>(formModel: T) {
  return {
    ...formModel,
    requestShouldReEncrypt: formModel.requestShouldReEncrypt === true || formModel.requestShouldReEncrypt === '1',
    responseShouldReEncrypt: formModel.responseShouldReEncrypt === true || formModel.responseShouldReEncrypt === '1',
    requestFieldMappingList: (formModel.requestFieldMappingList || []).map(cleanFieldMappingForSubmit),
    responseFieldMappingList: (formModel.responseFieldMappingList || []).map(cleanFieldMappingForSubmit),
  };
}

export function validateTaskFieldMappingsForSubmit(formModel: TaskFieldMappingSubmitModel): SubmitValidationResult {
  if (formModel.requestTransform) {
    const result = validateFieldMappingListForSubmit('请求', formModel.requestFieldMappingList || []);
    if (!result.valid) {
      return result;
    }
  }

  if (formModel.responseTransform) {
    const result = validateFieldMappingListForSubmit('响应', formModel.responseFieldMappingList || []);
    if (!result.valid) {
      return result;
    }
  }

  return { valid: true };
}

function validateFieldMappingListForSubmit(label: string, list: FieldMappingRow[]): SubmitValidationResult {
  if (!list.length) {
    return { valid: false, message: `请至少配置一条${label}字段映射` };
  }

  for (let index = 0; index < list.length; index += 1) {
    const row = list[index];
    const prefix = `第${index + 1}条${label}字段映射`;
    if (isEmptyValue(row.sourceFieldId)) {
      return { valid: false, message: `${prefix}请选择源字段` };
    }
    if (isEmptyValue(row.targetFieldId)) {
      return { valid: false, message: `${prefix}请选择目标字段` };
    }
    if (isEmptyValue(row.mappingMode)) {
      return { valid: false, message: `${prefix}请选择取值模式` };
    }
    if (row.mappingMode === 'STATIC_VALUE' && isEmptyValue(row.staticValue)) {
      return { valid: false, message: `${prefix}请输入静态值` };
    }
    if (row.mappingMode === 'VALUE_MAPPING' && isEmptyValue(row.valueMappingId)) {
      return { valid: false, message: `${prefix}请选择值映射规则` };
    }
  }

  return { valid: true };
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

function getComposeDescription(
  mappingMode: MappingMode,
  sourceFieldPaths: string[],
  separator: string,
  staticValue?: string,
  valueMappingId?: number | string,
) {
  if (mappingMode === 'STATIC_VALUE') {
    return staticValue || '';
  }

  if (mappingMode === 'VALUE_MAPPING') {
    return valueMappingId ? `值映射规则：${valueMappingId}` : '';
  }

  if (mappingMode === 'ADVANCED' && sourceFieldPaths.length) {
    return sourceFieldPaths.join(` ${separator || ''} `);
  }

  return '';
}
