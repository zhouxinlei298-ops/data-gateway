import assert from 'node:assert/strict';
import { test } from 'node:test';

const moduleUrl = process.env.FIELD_MAPPING_UTILS_MODULE;

if (!moduleUrl) {
  throw new Error('FIELD_MAPPING_UTILS_MODULE is required');
}

const { buildTaskSubmitData, cleanFieldMappingForSubmit, validateTaskFieldMappingsForSubmit } = await import(moduleUrl);

function dirtyRow(mappingMode, overrides = {}) {
  return {
    id: 1,
    localId: 'local-1',
    sourceFieldId: 10,
    sourceFieldCode: 'sourceCode',
    sourceFieldName: 'Source Name',
    targetFieldId: 20,
    targetFieldCode: 'targetCode',
    targetFieldName: 'Target Name',
    mappingMode,
    staticValue: 'ERP',
    defaultValue: 'legacy-default',
    valueMappingId: 99,
    valueMapping: { A: 'B' },
    conditionRuleId: 102,
    defaultRuleId: 101,
    composeRuleId: 103,
    typeConversionRuleId: 104,
    transformExpr: JSON.stringify({
      defaultValueRule: { value: 'UNKNOWN' },
      conditionRule: { rightValue: 'PAID' },
      composeRule: { sourceFieldPaths: ['/firstName', '/lastName'], separator: ' ' },
      typeConversionRule: { sourcePattern: 'yyyyMMdd', targetPattern: 'yyyy-MM-dd' },
    }),
    sourceFieldPaths: ['/firstName', '/lastName'],
    separator: ' ',
    defaultRuleParams: { value: 'UNKNOWN' },
    conditionRuleParams: { rightValue: 'PAID' },
    composeRuleParams: { sourceFieldPaths: ['/firstName', '/lastName'], separator: ' ' },
    typeConversionParams: { sourcePattern: 'yyyyMMdd', targetPattern: 'yyyy-MM-dd' },
    mappingModeName: '模式名称',
    composeDescription: '合成描述',
    ruleConfig: '{}',
    ...overrides,
  };
}

function assertFrontendOnlyKeysRemoved(payload) {
  [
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
  ].forEach((key) => {
    assert.equal(key in payload, false, `${key} should be removed`);
  });
}

test('SOURCE_VALUE submit payload keeps only source default and type conversion rules', () => {
  const payload = cleanFieldMappingForSubmit(dirtyRow('SOURCE_VALUE'));

  assert.equal(payload.mappingMode, 'SOURCE_VALUE');
  assert.equal(payload.sourceFieldId, 10);
  assert.equal(payload.targetFieldId, 20);
  assert.equal(payload.defaultRuleId, 101);
  assert.equal(payload.typeConversionRuleId, 104);
  assert.equal(typeof payload.transformExpr, 'string');
  assert.equal('staticValue' in payload, false);
  assert.equal('defaultValue' in payload, false);
  assert.equal('valueMappingId' in payload, false);
  assert.equal('conditionRuleId' in payload, false);
  assert.equal('composeRuleId' in payload, false);
  assertFrontendOnlyKeysRemoved(payload);
});

test('STATIC_VALUE submit payload keeps static value and type conversion rule only', () => {
  const payload = cleanFieldMappingForSubmit(dirtyRow('STATIC_VALUE'));

  assert.equal(payload.mappingMode, 'STATIC_VALUE');
  assert.equal(payload.staticValue, 'ERP');
  assert.equal(payload.typeConversionRuleId, 104);
  assert.equal(typeof payload.transformExpr, 'string');
  assert.equal('defaultValue' in payload, false);
  assert.equal('defaultRuleId' in payload, false);
  assert.equal('valueMappingId' in payload, false);
  assert.equal('conditionRuleId' in payload, false);
  assert.equal('composeRuleId' in payload, false);
  assertFrontendOnlyKeysRemoved(payload);
});

test('VALUE_MAPPING submit payload keeps value mapping id and removes rule snapshot', () => {
  const payload = cleanFieldMappingForSubmit(dirtyRow('VALUE_MAPPING'));

  assert.equal(payload.mappingMode, 'VALUE_MAPPING');
  assert.equal(payload.valueMappingId, 99);
  assert.equal('staticValue' in payload, false);
  assert.equal('defaultValue' in payload, false);
  assert.equal('defaultRuleId' in payload, false);
  assert.equal('conditionRuleId' in payload, false);
  assert.equal('composeRuleId' in payload, false);
  assert.equal('typeConversionRuleId' in payload, false);
  assert.equal('transformExpr' in payload, false);
  assertFrontendOnlyKeysRemoved(payload);
});

test('ADVANCED submit payload keeps advanced rules and removes static/value mapping fields', () => {
  const payload = cleanFieldMappingForSubmit(dirtyRow('ADVANCED'));

  assert.equal(payload.mappingMode, 'ADVANCED');
  assert.equal(payload.defaultRuleId, 101);
  assert.equal(payload.conditionRuleId, 102);
  assert.equal(payload.composeRuleId, 103);
  assert.equal(payload.typeConversionRuleId, 104);
  assert.equal(typeof payload.transformExpr, 'string');
  assert.equal('staticValue' in payload, false);
  assert.equal('valueMappingId' in payload, false);
  assertFrontendOnlyKeysRemoved(payload);
});

test('task submit payload converts encrypt flags and cleans request/response mappings', () => {
  const payload = buildTaskSubmitData({
    id: null,
    requestShouldReEncrypt: '1',
    responseShouldReEncrypt: '0',
    requestTransform: true,
    responseTransform: true,
    requestFieldMappingList: [dirtyRow('SOURCE_VALUE')],
    responseFieldMappingList: [dirtyRow('VALUE_MAPPING')],
  });

  assert.equal(payload.requestShouldReEncrypt, true);
  assert.equal(payload.responseShouldReEncrypt, false);
  assert.equal(payload.requestFieldMappingList.length, 1);
  assert.equal(payload.responseFieldMappingList.length, 1);
  assert.equal('staticValue' in payload.requestFieldMappingList[0], false);
  assert.equal(payload.responseFieldMappingList[0].valueMappingId, 99);
  assert.equal('transformExpr' in payload.responseFieldMappingList[0], false);
});

test('task submit validation rejects enabled request transform without mappings', () => {
  const result = validateTaskFieldMappingsForSubmit({
    requestTransform: true,
    requestFieldMappingList: [],
    responseTransform: false,
    responseFieldMappingList: [],
  });

  assert.deepEqual(result, { valid: false, message: '请至少配置一条请求字段映射' });
});

test('task submit validation rejects enabled response transform without mappings', () => {
  const result = validateTaskFieldMappingsForSubmit({
    requestTransform: false,
    requestFieldMappingList: [],
    responseTransform: true,
    responseFieldMappingList: [],
  });

  assert.deepEqual(result, { valid: false, message: '请至少配置一条响应字段映射' });
});

test('task submit validation rejects invalid field mapping rows', () => {
  const missingSource = validateTaskFieldMappingsForSubmit({
    requestTransform: true,
    requestFieldMappingList: [dirtyRow('SOURCE_VALUE', { sourceFieldId: undefined })],
  });
  const missingStaticValue = validateTaskFieldMappingsForSubmit({
    requestTransform: true,
    requestFieldMappingList: [dirtyRow('STATIC_VALUE', { staticValue: '' })],
  });
  const missingValueMapping = validateTaskFieldMappingsForSubmit({
    requestTransform: true,
    requestFieldMappingList: [dirtyRow('VALUE_MAPPING', { valueMappingId: undefined })],
  });
  const missingResponseValueMapping = validateTaskFieldMappingsForSubmit({
    responseTransform: true,
    responseFieldMappingList: [dirtyRow('VALUE_MAPPING', { valueMappingId: undefined })],
  });

  assert.deepEqual(missingSource, { valid: false, message: '第1条请求字段映射请选择源字段' });
  assert.deepEqual(missingStaticValue, { valid: false, message: '第1条请求字段映射请输入静态值' });
  assert.deepEqual(missingValueMapping, { valid: false, message: '第1条请求字段映射请选择值映射规则' });
  assert.deepEqual(missingResponseValueMapping, { valid: false, message: '第1条响应字段映射请选择值映射规则' });
});
