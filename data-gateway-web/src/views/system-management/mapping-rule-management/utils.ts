import { MappingRulePayload, MappingRuleType } from '@/api/mapping-rule';

export interface TemplateParamOption {
  label: string;
  value: string;
}

export interface TemplateParam {
  name: string;
  label: string;
  type: 'SOURCE_FIELD_PATHS' | 'SOURCE_FIELD_PATH' | 'TEXT' | 'NUMBER' | 'SELECT' | 'TEXT_ARRAY' | 'EXPRESSION';
  required?: boolean;
  defaultStrategy?: string;
  placeholder?: string;
  defaultValue?: string | number | string[];
  options?: TemplateParamOption[];
}

export interface MappingRuleTemplate {
  id?: number | string;
  templateCode: string;
  templateName: string;
  ruleType: MappingRuleType;
  ruleConfig: string;
  templateParams: TemplateParam[];
}

export const RULE_TYPE_OPTIONS: Array<{ label: string; value: MappingRuleType }> = [
  { label: '默认值', value: 'DEFAULT' },
  { label: '条件映射', value: 'CONDITION' },
  { label: '字段合成', value: 'COMPOSE' },
  { label: '类型转换', value: 'TYPE_CONVERSION' },
];

export const TEMPLATE_PARAM_TYPE_OPTIONS = [
  { label: '源字段路径多选', value: 'SOURCE_FIELD_PATHS' },
  { label: '源字段路径单选', value: 'SOURCE_FIELD_PATH' },
  { label: '文本', value: 'TEXT' },
  { label: '数字', value: 'NUMBER' },
  { label: '下拉', value: 'SELECT' },
  { label: '文本数组', value: 'TEXT_ARRAY' },
  { label: '表达式', value: 'EXPRESSION' },
];

export const DEFAULT_STRATEGY_OPTIONS = [
  { label: '无', value: '' },
  { label: '当前源字段', value: 'CURRENT_SOURCE_FIELD' },
];

const TEMPLATE_PARAM_TYPE_BY_NAME: Record<string, TemplateParam['type']> = {
  sourceFieldPath: 'SOURCE_FIELD_PATH',
  sourceFieldPaths: 'SOURCE_FIELD_PATHS',
  separator: 'TEXT',
  rightValue: 'TEXT',
  template: 'TEXT',
  value: 'TEXT',
  key: 'TEXT',
  expression: 'EXPRESSION',
  sourcePattern: 'TEXT',
  targetPattern: 'TEXT',
  scale: 'NUMBER',
  roundingMode: 'SELECT',
  trueValues: 'TEXT_ARRAY',
  falseValues: 'TEXT_ARRAY',
  numberType: 'SELECT',
};

export const BUILTIN_RULE_CODES = [
  'DEFAULT_FIELD_MAPPING_VALUE',
  'DEFAULT_STATIC_VALUE',
  'DEFAULT_CONFIG_VALUE',
  'DEFAULT_EXPRESSION_VALUE',
  'CONDITION_SOURCE_EQ_VALUE',
  'CONDITION_SOURCE_NOT_EMPTY',
  'COMPOSE_SEPARATOR_VALUE',
  'TYPE_DATE_FORMAT_VALUE',
  'TYPE_DECIMAL_SCALE_VALUE',
  'TYPE_BOOLEAN_NORMALIZE_VALUE',
  'TYPE_NUMBER_NORMALIZE_VALUE',
];

export const RULE_CONFIG_TEMPLATES: Record<MappingRuleType, string> = {
  DEFAULT: '{"type":"STATIC","value":"${value}"}',
  CONDITION: '{"leftPath":"${sourceFieldPath}","operator":"EQ","rightValue":"${rightValue}"}',
  COMPOSE: '{"type":"TEMPLATE","sourceFieldPaths":["${sourceFieldPaths}"],"separator":"${separator}"}',
  TYPE_CONVERSION: '{"type":"DATE_FORMAT","sourcePattern":"${sourcePattern}","targetPattern":"${targetPattern}"}',
};

export const MAPPING_RULE_TEMPLATES: Record<MappingRuleType, MappingRuleTemplate[]> = {
  DEFAULT: [
    {
      id: 10000,
      templateCode: 'DEFAULT_FIELD_MAPPING_VALUE',
      templateName: '字段映射默认值',
      ruleType: 'DEFAULT',
      ruleConfig: '{"type":"FIELD_MAPPING","value":"${value}"}',
      templateParams: [{ name: 'value', label: '默认值', type: 'TEXT', required: false, placeholder: '请输入字段映射默认值' }],
    },
    {
      id: 10001,
      templateCode: 'DEFAULT_STATIC_VALUE',
      templateName: '静态默认值',
      ruleType: 'DEFAULT',
      ruleConfig: '{"type":"STATIC","value":"${value}"}',
      templateParams: [{ name: 'value', label: '默认值', type: 'TEXT', required: true, placeholder: '请输入默认值' }],
    },
    {
      id: 10002,
      templateCode: 'DEFAULT_CONFIG_VALUE',
      templateName: '配置默认值',
      ruleType: 'DEFAULT',
      ruleConfig: '{"type":"CONFIG","key":"${key}"}',
      templateParams: [{ name: 'key', label: '配置键', type: 'TEXT', required: true, placeholder: '请输入配置键' }],
    },
    {
      id: 10003,
      templateCode: 'DEFAULT_EXPRESSION_VALUE',
      templateName: '表达式默认值',
      ruleType: 'DEFAULT',
      ruleConfig: '{"type":"EXPRESSION","expression":"${expression}"}',
      templateParams: [{ name: 'expression', label: '默认值表达式', type: 'EXPRESSION', required: true, placeholder: '请输入白名单表达式' }],
    },
  ],
  CONDITION: [
    {
      id: 20001,
      templateCode: 'CONDITION_SOURCE_EQ_VALUE',
      templateName: '源字段等于固定值',
      ruleType: 'CONDITION',
      ruleConfig: '{"leftPath":"${sourceFieldPath}","operator":"EQ","rightValue":"${rightValue}"}',
      templateParams: [
        {
          name: 'sourceFieldPath',
          label: '条件源字段',
          type: 'SOURCE_FIELD_PATH',
          required: true,
          defaultStrategy: 'CURRENT_SOURCE_FIELD',
          placeholder: '请选择条件源字段',
        },
        { name: 'rightValue', label: '比较值', type: 'TEXT', required: true, placeholder: '请输入比较值' },
      ],
    },
    {
      id: 20002,
      templateCode: 'CONDITION_SOURCE_NOT_EMPTY',
      templateName: '源字段非空',
      ruleType: 'CONDITION',
      ruleConfig: '{"leftPath":"${sourceFieldPath}","operator":"NOT_EMPTY"}',
      templateParams: [
        {
          name: 'sourceFieldPath',
          label: '条件源字段',
          type: 'SOURCE_FIELD_PATH',
          required: true,
          defaultStrategy: 'CURRENT_SOURCE_FIELD',
          placeholder: '请选择条件源字段',
        },
      ],
    },
  ],
  COMPOSE: [
    {
      id: 30001,
      templateCode: 'COMPOSE_SEPARATOR_VALUE',
      templateName: '按分隔符合成字段',
      ruleType: 'COMPOSE',
      ruleConfig: '{"type":"TEMPLATE","sourceFieldPaths":["${sourceFieldPaths}"],"separator":"${separator}"}',
      templateParams: [
        { name: 'sourceFieldPaths', label: '合成源字段', type: 'SOURCE_FIELD_PATHS', required: true, placeholder: '请选择合成源字段' },
        { name: 'separator', label: '分隔符', type: 'TEXT', required: true, placeholder: '例如 .、-、/、空格' },
      ],
    },
  ],
  TYPE_CONVERSION: [
    {
      id: 40001,
      templateCode: 'TYPE_DATE_FORMAT_VALUE',
      templateName: '日期格式转换',
      ruleType: 'TYPE_CONVERSION',
      ruleConfig: '{"type":"DATE_FORMAT","sourcePattern":"${sourcePattern}","targetPattern":"${targetPattern}"}',
      templateParams: [
        { name: 'sourcePattern', label: '源日期格式', type: 'TEXT', required: true, placeholder: '例如 yyyyMMdd' },
        { name: 'targetPattern', label: '目标日期格式', type: 'TEXT', required: true, placeholder: '例如 yyyy-MM-dd' },
      ],
    },
    {
      id: 40002,
      templateCode: 'TYPE_DECIMAL_SCALE_VALUE',
      templateName: '小数精度转换',
      ruleType: 'TYPE_CONVERSION',
      ruleConfig: '{"type":"DECIMAL_SCALE","scale":"${scale}","roundingMode":"${roundingMode}"}',
      templateParams: [
        { name: 'scale', label: '小数位数', type: 'NUMBER', required: true, placeholder: '请输入小数位数' },
        {
          name: 'roundingMode',
          label: '舍入模式',
          type: 'SELECT',
          required: true,
          options: [
            { label: '四舍五入', value: 'HALF_UP' },
            { label: '直接截断', value: 'DOWN' },
            { label: '向上进位', value: 'UP' },
          ],
        },
      ],
    },
    {
      id: 40003,
      templateCode: 'TYPE_BOOLEAN_NORMALIZE_VALUE',
      templateName: '布尔值标准化',
      ruleType: 'TYPE_CONVERSION',
      ruleConfig: '{"type":"BOOLEAN_NORMALIZE","trueValues":"${trueValues}","falseValues":"${falseValues}"}',
      templateParams: [
        { name: 'trueValues', label: '真值集合', type: 'TEXT_ARRAY', required: true, placeholder: '输入后回车添加，例如 true、Y、1' },
        { name: 'falseValues', label: '假值集合', type: 'TEXT_ARRAY', required: true, placeholder: '输入后回车添加，例如 false、N、0' },
      ],
    },
    {
      id: 40004,
      templateCode: 'TYPE_NUMBER_NORMALIZE_VALUE',
      templateName: '数字类型转换',
      ruleType: 'TYPE_CONVERSION',
      ruleConfig: '{"type":"NUMBER_NORMALIZE","numberType":"${numberType}"}',
      templateParams: [
        {
          name: 'numberType',
          label: '数字类型',
          type: 'SELECT',
          required: true,
          options: [
            { label: '整数', value: 'INTEGER' },
            { label: '长整数', value: 'LONG' },
            { label: '小数', value: 'DECIMAL' },
          ],
        },
      ],
    },
  ],
};

const MAPPING_RULE_TEMPLATE_LIST = Object.values(MAPPING_RULE_TEMPLATES).flat();

export const RULE_CONFIG_CODE_TEMPLATES = MAPPING_RULE_TEMPLATE_LIST.reduce<Record<string, string>>((templates, item) => {
  templates[item.templateCode] = item.ruleConfig;
  return templates;
}, {});

export const TEMPLATE_PARAMS_TEMPLATES = MAPPING_RULE_TEMPLATE_LIST.reduce<Record<string, TemplateParam[]>>((templates, item) => {
  templates[item.templateCode] = item.templateParams;
  return templates;
}, {});

export function getRuleTypeName(ruleType?: string) {
  return RULE_TYPE_OPTIONS.find((item) => item.value === ruleType)?.label || '';
}

export function getStatusName(status?: boolean) {
  return status ? '启用' : '禁用';
}

export function parseJsonStrict(value: string, fieldName: string) {
  try {
    return JSON.parse(value);
  } catch {
    throw new Error(`${fieldName} 不是合法 JSON`);
  }
}

export function formatJson(value?: string) {
  if (!value) {
    return '';
  }
  return JSON.stringify(JSON.parse(value), null, 2);
}

export function parseTemplateParams(value?: string): TemplateParam[] {
  if (!value) {
    return [];
  }
  const parsed = parseJsonStrict(value, '模板参数');
  if (!Array.isArray(parsed)) {
    throw new Error('模板参数必须是数组 JSON');
  }
  return parsed as TemplateParam[];
}

export function validateTemplateParamsList(params: TemplateParam[]) {
  const names = new Set<string>();

  for (const param of params) {
    if (!param.name) {
      return '模板参数存在未填写的参数名';
    }
    if (!param.label) {
      return `模板参数 ${param.name} 未填写标签`;
    }
    if (!param.type) {
      return `模板参数 ${param.name} 未选择类型`;
    }
    if (names.has(param.name)) {
      return `模板参数 ${param.name} 重复`;
    }
    names.add(param.name);

    const expectedType = TEMPLATE_PARAM_TYPE_BY_NAME[param.name];
    if (expectedType && param.type !== expectedType) {
      return `模板参数 ${param.name} 类型必须是 ${expectedType}`;
    }
    if (param.defaultStrategy && param.defaultStrategy !== 'CURRENT_SOURCE_FIELD') {
      return `模板参数 ${param.name} 默认策略不支持`;
    }
    if (param.defaultStrategy === 'CURRENT_SOURCE_FIELD' && param.type !== 'SOURCE_FIELD_PATH') {
      return `模板参数 ${param.name} 默认策略仅支持源字段路径单选`;
    }
    if (param.type === 'SELECT' && (!param.options || param.options.length === 0)) {
      return `下拉参数 ${param.name} 必须配置选项`;
    }
  }

  return '';
}

export function inferTemplateParamsFromRuleConfig(ruleConfig?: string): TemplateParam[] {
  if (!ruleConfig) {
    return [];
  }

  const paramNames = new Set<string>();
  const placeholderPattern = /\$\{([a-zA-Z_][\w]*)\}/g;
  let match = placeholderPattern.exec(ruleConfig);

  while (match) {
    paramNames.add(match[1]);
    match = placeholderPattern.exec(ruleConfig);
  }

  return Array.from(paramNames).map((name) => ({
    name,
    label: name,
    type: 'TEXT',
    required: true,
    placeholder: `请输入${name}`,
    defaultStrategy: '',
    defaultValue: '',
    options: [],
  }));
}

export function validateRulePayload(payload: MappingRulePayload) {
  if (!payload.ruleCode) {
    return '请输入规则编码';
  }
  if (!payload.ruleName) {
    return '请输入规则名称';
  }
  if (!payload.ruleType) {
    return '请选择规则类型';
  }
  if (!payload.ruleConfig) {
    return '请输入规则配置';
  }

  parseJsonStrict(payload.ruleConfig, '规则配置');
  const templateParams = parseTemplateParams(payload.templateParams);
  const templateParamsError = validateTemplateParamsList(templateParams);
  if (templateParamsError) {
    return templateParamsError;
  }

  return '';
}
