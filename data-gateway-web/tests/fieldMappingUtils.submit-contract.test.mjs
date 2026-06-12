import assert from 'node:assert/strict';
import { test } from 'node:test';

const moduleUrl = process.env.FIELD_MAPPING_UTILS_MODULE;

if (!moduleUrl) {
  throw new Error('FIELD_MAPPING_UTILS_MODULE is required');
}

const { cleanFieldMappingForSubmit } = await import(moduleUrl);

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
