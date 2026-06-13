import { MappingRulePayload, MappingRuleType } from '@/api/mapping-rule';
import {
  MappingRuleSkeletonComponent,
  MappingRuleSkeletonVO,
  MappingRuleTemplateDefaultStrategy,
  MappingRuleTemplateParamType,
} from '@/api/mapping-rule-template';

export interface TemplateParamOption {
  label: string;
  value: string;
}

export interface TemplateParam {
  name: string;
  label: string;
  type: MappingRuleTemplateParamType;
  required?: boolean;
  defaultStrategy?: MappingRuleTemplateDefaultStrategy | '';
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

export type RuleSkeletonValue = string | number | string[];

export interface RuleSkeletonField {
  name: string;
  label: string;
  component: MappingRuleSkeletonComponent;
  placeholder?: string;
  options?: TemplateParamOption[];
  help?: string;
}

export interface RuleSkeletonSubtype {
  value: string;
  label: string;
  description?: string;
  fields: RuleSkeletonField[];
}

export interface RuleSkeletonConfig {
  typeField?: string;
  typeLabel?: string;
  subtypes: RuleSkeletonSubtype[];
}

export type RuleSkeletonConfigMap = Record<MappingRuleType, RuleSkeletonConfig>;

export type RuleSkeletonState = Record<string, RuleSkeletonValue>;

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
  { label: '当前源字段', value: 'CURRENT_SOURCE_FIELD' satisfies MappingRuleTemplateDefaultStrategy },
];

export const TEMPLATE_PARAM_TYPE_BY_NAME: Record<string, TemplateParam['type']> = {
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

const TEMPLATE_PARAM_META_BY_NAME: Record<string, Pick<TemplateParam, 'label' | 'placeholder'>> = {
  sourceFieldPath: { label: '条件源字段', placeholder: '请选择条件源字段' },
  sourceFieldPaths: { label: '合成源字段', placeholder: '请选择合成源字段' },
  separator: { label: '分隔符', placeholder: '例如 .、-、/、空格' },
  rightValue: { label: '比较值', placeholder: '请输入比较值' },
  template: { label: '合成模板', placeholder: '例如 ${firstName}-${lastName}' },
  value: { label: '默认值', placeholder: '请输入默认值' },
  key: { label: '配置键', placeholder: '请输入配置键' },
  expression: { label: '默认值表达式', placeholder: '请输入默认值表达式' },
  sourcePattern: { label: '源日期格式', placeholder: '例如 yyyyMMdd' },
  targetPattern: { label: '目标日期格式', placeholder: '例如 yyyy-MM-dd' },
  scale: { label: '小数位数', placeholder: '请输入小数位数' },
  roundingMode: { label: '舍入模式', placeholder: '请选择舍入模式' },
  trueValues: { label: '真值集合', placeholder: '输入后回车添加，例如 true、Y、1' },
  falseValues: { label: '假值集合', placeholder: '输入后回车添加，例如 false、N、0' },
  numberType: { label: '数字类型', placeholder: '请选择数字类型' },
};

export function getTemplateParamDisplayLabel(param: Pick<TemplateParam, 'name' | 'label'>) {
  return param.label || TEMPLATE_PARAM_META_BY_NAME[param.name]?.label || param.name;
}

export function getTemplateParamDisplayPlaceholder(param: Pick<TemplateParam, 'name' | 'label' | 'placeholder'>) {
  return param.placeholder || TEMPLATE_PARAM_META_BY_NAME[param.name]?.placeholder || `请输入${getTemplateParamDisplayLabel(param)}`;
}

const ROUNDING_MODE_OPTIONS: TemplateParamOption[] = [
  { label: '四舍五入', value: 'HALF_UP' },
  { label: '直接截断', value: 'DOWN' },
  { label: '向上进位', value: 'UP' },
];

const NUMBER_TYPE_OPTIONS: TemplateParamOption[] = [
  { label: '整数', value: 'INTEGER' },
  { label: '长整数', value: 'LONG' },
  { label: '小数', value: 'DECIMAL' },
];

export const RULE_SKELETON_CONFIGS: RuleSkeletonConfigMap = {
  DEFAULT: {
    typeField: 'type',
    typeLabel: '默认值来源',
    subtypes: [
      {
        value: 'STATIC',
        label: '静态值',
        description: 'DefaultValueRule.type=STATIC，缺值时直接使用 value。',
        fields: [{ name: 'value', label: '默认值', component: 'input', placeholder: '${value}' }],
      },
      {
        value: 'FIELD_MAPPING',
        label: '字段映射默认值',
        description: 'DefaultValueRule.type=FIELD_MAPPING，用于兼容字段映射 defaultValue。',
        fields: [{ name: 'value', label: '字段默认值', component: 'input', placeholder: '${value}' }],
      },
      {
        value: 'CONFIG',
        label: '配置默认值',
        description: 'DefaultValueRule.type=CONFIG，通过受控配置 key 读取默认值。',
        fields: [{ name: 'key', label: '配置键', component: 'input', placeholder: '${key}' }],
      },
      {
        value: 'EXPRESSION',
        label: '表达式默认值',
        description: 'DefaultValueRule.type=EXPRESSION，使用后端白名单表达式。',
        fields: [{ name: 'expression', label: '表达式', component: 'textarea', placeholder: '${expression}' }],
      },
    ],
  },
  CONDITION: {
    typeLabel: '条件结构',
    subtypes: [
      {
        value: 'EQ',
        label: '源字段等于固定值',
        description: 'MappingConditionRule.operator=EQ，需要 leftPath 和 rightValue。',
        fields: [
          { name: 'leftPath', label: '左侧源字段路径', component: 'input', placeholder: '${sourceFieldPath}' },
          { name: 'rightValue', label: '比较值', component: 'input', placeholder: '${rightValue}' },
        ],
      },
      {
        value: 'NE',
        label: '源字段不等于固定值',
        description: 'MappingConditionRule.operator=NE，需要 leftPath 和 rightValue。',
        fields: [
          { name: 'leftPath', label: '左侧源字段路径', component: 'input', placeholder: '${sourceFieldPath}' },
          { name: 'rightValue', label: '比较值', component: 'input', placeholder: '${rightValue}' },
        ],
      },
      {
        value: 'IN',
        label: '源字段在候选集合中',
        description: 'MappingConditionRule.operator=IN，rightValue 使用逗号分隔候选值。',
        fields: [
          { name: 'leftPath', label: '左侧源字段路径', component: 'input', placeholder: '${sourceFieldPath}' },
          { name: 'rightValue', label: '候选值集合', component: 'input', placeholder: '${rightValue}', help: '多个候选值使用英文逗号分隔，例如 PAID,PENDING。' },
        ],
      },
      {
        value: 'NOT_IN',
        label: '源字段不在候选集合中',
        description: 'MappingConditionRule.operator=NOT_IN，rightValue 使用逗号分隔候选值。',
        fields: [
          { name: 'leftPath', label: '左侧源字段路径', component: 'input', placeholder: '${sourceFieldPath}' },
          { name: 'rightValue', label: '候选值集合', component: 'input', placeholder: '${rightValue}', help: '多个候选值使用英文逗号分隔，例如 PAID,PENDING。' },
        ],
      },
      {
        value: 'CONTAINS',
        label: '源字段包含固定值',
        description: 'MappingConditionRule.operator=CONTAINS，需要 leftPath 和 rightValue。',
        fields: [
          { name: 'leftPath', label: '左侧源字段路径', component: 'input', placeholder: '${sourceFieldPath}' },
          { name: 'rightValue', label: '包含值', component: 'input', placeholder: '${rightValue}' },
        ],
      },
      {
        value: 'NOT_CONTAINS',
        label: '源字段不包含固定值',
        description: 'MappingConditionRule.operator=NOT_CONTAINS，需要 leftPath 和 rightValue。',
        fields: [
          { name: 'leftPath', label: '左侧源字段路径', component: 'input', placeholder: '${sourceFieldPath}' },
          { name: 'rightValue', label: '包含值', component: 'input', placeholder: '${rightValue}' },
        ],
      },
      {
        value: 'STARTS_WITH',
        label: '源字段以前缀开头',
        description: 'MappingConditionRule.operator=STARTS_WITH，需要 leftPath 和 rightValue。',
        fields: [
          { name: 'leftPath', label: '左侧源字段路径', component: 'input', placeholder: '${sourceFieldPath}' },
          { name: 'rightValue', label: '前缀值', component: 'input', placeholder: '${rightValue}' },
        ],
      },
      {
        value: 'ENDS_WITH',
        label: '源字段以后缀结尾',
        description: 'MappingConditionRule.operator=ENDS_WITH，需要 leftPath 和 rightValue。',
        fields: [
          { name: 'leftPath', label: '左侧源字段路径', component: 'input', placeholder: '${sourceFieldPath}' },
          { name: 'rightValue', label: '后缀值', component: 'input', placeholder: '${rightValue}' },
        ],
      },
      {
        value: 'EMPTY',
        label: '源字段为空',
        description: 'MappingConditionRule.operator=EMPTY，只需要 leftPath。',
        fields: [{ name: 'leftPath', label: '左侧源字段路径', component: 'input', placeholder: '${sourceFieldPath}' }],
      },
      {
        value: 'NOT_EMPTY',
        label: '源字段非空',
        description: 'MappingConditionRule.operator=NOT_EMPTY，只需要 leftPath。',
        fields: [{ name: 'leftPath', label: '左侧源字段路径', component: 'input', placeholder: '${sourceFieldPath}' }],
      },
    ],
  },
  COMPOSE: {
    typeField: 'type',
    typeLabel: '合成方式',
    subtypes: [
      {
        value: 'TEMPLATE',
        label: '模板合成',
        description: 'ComposeRule.type=TEMPLATE，通过 sourceFieldPaths 读取源值后渲染 template。',
        fields: [
          {
            name: 'sourceFieldPaths',
            label: '合成源字段路径',
            component: 'tags',
            placeholder: '${sourceFieldPaths}',
            help: '模板参数中会渲染为源字段多选；JSON 中保持数组结构。',
          },
          { name: 'separator', label: '分隔符', component: 'input', placeholder: '${separator}' },
          {
            name: 'template',
            label: '合成模板',
            component: 'textarea',
            placeholder: '${template}',
            help: '运行期合成模板支持按源字段末级名称替换，例如 ${firstName}-${lastName}。',
          },
        ],
      },
    ],
  },
  TYPE_CONVERSION: {
    typeField: 'type',
    typeLabel: '转换类型',
    subtypes: [
      {
        value: 'DATE_FORMAT',
        label: '日期格式转换',
        description: 'TypeConversionRule.type=DATE_FORMAT，需要 sourcePattern 和 targetPattern。',
        fields: [
          { name: 'sourcePattern', label: '源日期格式', component: 'input', placeholder: '${sourcePattern}' },
          { name: 'targetPattern', label: '目标日期格式', component: 'input', placeholder: '${targetPattern}' },
        ],
      },
      {
        value: 'DECIMAL_SCALE',
        label: '小数精度转换',
        description: 'TypeConversionRule.type=DECIMAL_SCALE，需要 scale 和 roundingMode。',
        fields: [
          { name: 'scale', label: '小数位数', component: 'input', placeholder: '${scale}' },
          { name: 'roundingMode', label: '舍入模式', component: 'select', placeholder: '${roundingMode}', options: ROUNDING_MODE_OPTIONS },
        ],
      },
      {
        value: 'BOOLEAN_NORMALIZE',
        label: '布尔值标准化',
        description: 'TypeConversionRule.type=BOOLEAN_NORMALIZE，需要 trueValues 和 falseValues。',
        fields: [
          { name: 'trueValues', label: '真值集合', component: 'tags', placeholder: '${trueValues}' },
          { name: 'falseValues', label: '假值集合', component: 'tags', placeholder: '${falseValues}' },
        ],
      },
      {
        value: 'NUMBER_NORMALIZE',
        label: '数字类型转换',
        description: 'TypeConversionRule.type=NUMBER_NORMALIZE，需要 numberType。',
        fields: [{ name: 'numberType', label: '数字类型', component: 'select', placeholder: '${numberType}', options: NUMBER_TYPE_OPTIONS }],
      },
    ],
  },
};

export const BUILTIN_RULE_CODES = [
  'DEFAULT_STATIC_VALUE',
  'DEFAULT_CONFIG_VALUE',
  'DEFAULT_EXPRESSION_VALUE',
  'CONDITION_SOURCE_EQ_VALUE',
  'CONDITION_SOURCE_NOT_EMPTY',
  'CONDITION_SOURCE_CONTAINS_VALUE',
  'CONDITION_SOURCE_IN_VALUES',
  'CONDITION_SOURCE_STARTS_WITH_VALUE',
  'COMPOSE_SEPARATOR_VALUE',
  'TYPE_DATE_FORMAT_VALUE',
  'TYPE_DECIMAL_SCALE_VALUE',
  'TYPE_BOOLEAN_NORMALIZE_VALUE',
  'TYPE_NUMBER_NORMALIZE_VALUE',
];

export const RULE_CONFIG_TEMPLATES: Record<MappingRuleType, string> = {
  DEFAULT: '{"type":"STATIC","value":"${value}"}',
  CONDITION: '{"leftPath":"${sourceFieldPath}","operator":"EQ","rightValue":"${rightValue}"}',
  COMPOSE: '{"type":"TEMPLATE","sourceFieldPaths":["${sourceFieldPaths}"],"separator":"${separator}","template":"${template}"}',
  TYPE_CONVERSION: '{"type":"DATE_FORMAT","sourcePattern":"${sourcePattern}","targetPattern":"${targetPattern}"}',
};

export const MAPPING_RULE_TEMPLATES: Record<MappingRuleType, MappingRuleTemplate[]> = {
  DEFAULT: [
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
      templateParams: [{ name: 'expression', label: '默认值表达式', type: 'EXPRESSION', required: true, placeholder: '请输入默认值表达式' }],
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
    {
      id: 20003,
      templateCode: 'CONDITION_SOURCE_CONTAINS_VALUE',
      templateName: '源字段包含固定值',
      ruleType: 'CONDITION',
      ruleConfig: '{"leftPath":"${sourceFieldPath}","operator":"CONTAINS","rightValue":"${rightValue}"}',
      templateParams: [
        {
          name: 'sourceFieldPath',
          label: '条件源字段',
          type: 'SOURCE_FIELD_PATH',
          required: true,
          defaultStrategy: 'CURRENT_SOURCE_FIELD',
          placeholder: '请选择条件源字段',
        },
        { name: 'rightValue', label: '包含值', type: 'TEXT', required: true, placeholder: '请输入包含值' },
      ],
    },
    {
      id: 20004,
      templateCode: 'CONDITION_SOURCE_IN_VALUES',
      templateName: '源字段在候选集合中',
      ruleType: 'CONDITION',
      ruleConfig: '{"leftPath":"${sourceFieldPath}","operator":"IN","rightValue":"${rightValue}"}',
      templateParams: [
        {
          name: 'sourceFieldPath',
          label: '条件源字段',
          type: 'SOURCE_FIELD_PATH',
          required: true,
          defaultStrategy: 'CURRENT_SOURCE_FIELD',
          placeholder: '请选择条件源字段',
        },
        { name: 'rightValue', label: '候选值集合', type: 'TEXT', required: true, placeholder: '多个值使用英文逗号分隔，例如 PAID,PENDING' },
      ],
    },
    {
      id: 20005,
      templateCode: 'CONDITION_SOURCE_STARTS_WITH_VALUE',
      templateName: '源字段以前缀开头',
      ruleType: 'CONDITION',
      ruleConfig: '{"leftPath":"${sourceFieldPath}","operator":"STARTS_WITH","rightValue":"${rightValue}"}',
      templateParams: [
        {
          name: 'sourceFieldPath',
          label: '条件源字段',
          type: 'SOURCE_FIELD_PATH',
          required: true,
          defaultStrategy: 'CURRENT_SOURCE_FIELD',
          placeholder: '请选择条件源字段',
        },
        { name: 'rightValue', label: '前缀值', type: 'TEXT', required: true, placeholder: '请输入前缀值' },
      ],
    },
  ],
  COMPOSE: [
    {
      id: 30001,
      templateCode: 'COMPOSE_SEPARATOR_VALUE',
      templateName: '按分隔符合成字段',
      ruleType: 'COMPOSE',
      ruleConfig: '{"type":"TEMPLATE","sourceFieldPaths":["${sourceFieldPaths}"],"separator":"${separator}","template":"${template}"}',
      templateParams: [
        { name: 'sourceFieldPaths', label: '合成源字段', type: 'SOURCE_FIELD_PATHS', required: true, placeholder: '请选择合成源字段' },
        { name: 'separator', label: '分隔符', type: 'TEXT', required: true, placeholder: '例如 .、-、/、空格' },
        { name: 'template', label: '合成模板', type: 'TEXT', required: true, placeholder: '例如 ${firstName}-${lastName}' },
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
          placeholder: '请选择舍入模式',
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
      ruleConfig: '{"type":"BOOLEAN_NORMALIZE","trueValues":["${trueValues}"],"falseValues":["${falseValues}"]}',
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
          placeholder: '请选择数字类型',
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

let activeRuleSkeletonConfigs: RuleSkeletonConfigMap = RULE_SKELETON_CONFIGS;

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

export function setRuleSkeletonConfigs(skeletons?: MappingRuleSkeletonVO[]) {
  const nextConfigs: RuleSkeletonConfigMap = { ...RULE_SKELETON_CONFIGS };

  (skeletons || []).forEach((skeleton) => {
    if (!isMappingRuleType(skeleton.ruleType) || !Array.isArray(skeleton.subtypes) || skeleton.subtypes.length === 0) {
      return;
    }
    nextConfigs[skeleton.ruleType] = {
      typeField: skeleton.typeField || undefined,
      typeLabel: skeleton.typeLabel || undefined,
      subtypes: skeleton.subtypes.map((subtype) => ({
        value: subtype.value,
        label: subtype.label,
        description: subtype.description,
        fields: (subtype.fields || []).map((field) => ({
          name: field.name,
          label: field.label,
          component: field.component || 'input',
          placeholder: field.placeholder,
          help: field.help,
          options: field.options || [],
        })),
      })),
    };
  });

  activeRuleSkeletonConfigs = nextConfigs;
}

export function getRuleSkeletonConfig(ruleType: MappingRuleType) {
  return activeRuleSkeletonConfigs[ruleType] || RULE_SKELETON_CONFIGS[ruleType];
}

export function getDefaultRuleSkeletonState(ruleType: MappingRuleType): RuleSkeletonState {
  const config = getRuleSkeletonConfig(ruleType);
  const subtype = config.subtypes[0];
  const state: RuleSkeletonState = {};
  if (config.typeField) {
    state[config.typeField] = subtype.value;
  } else if (ruleType === 'CONDITION') {
    state.operator = subtype.value;
  }
  subtype.fields.forEach((field) => {
    state[field.name] = defaultSkeletonFieldValue(field);
  });
  return state;
}

export function getRuleSkeletonSubtype(ruleType: MappingRuleType, state: RuleSkeletonState) {
  const config = getRuleSkeletonConfig(ruleType);
  const subtypeValue = String(config.typeField ? state[config.typeField] || '' : state.operator || '');
  return config.subtypes.find((item) => item.value === subtypeValue) || config.subtypes[0];
}

export function normalizeRuleSkeletonState(ruleType: MappingRuleType, state: RuleSkeletonState): RuleSkeletonState {
  const config = getRuleSkeletonConfig(ruleType);
  const subtype = getRuleSkeletonSubtype(ruleType, state);
  const next: RuleSkeletonState = {};
  if (config.typeField) {
    next[config.typeField] = subtype.value;
  } else if (ruleType === 'CONDITION') {
    next.operator = subtype.value;
  }
  subtype.fields.forEach((field) => {
    const value = state[field.name];
    next[field.name] = value === undefined || value === null || value === '' ? defaultSkeletonFieldValue(field) : value;
  });
  return next;
}

export function buildRuleConfigFromSkeleton(ruleType: MappingRuleType, state: RuleSkeletonState) {
  const normalizedState = normalizeRuleSkeletonState(ruleType, state);
  const subtype = getRuleSkeletonSubtype(ruleType, normalizedState);
  const payload: Record<string, RuleSkeletonValue> = {};
  const config = getRuleSkeletonConfig(ruleType);
  if (config.typeField) {
    payload[config.typeField] = subtype.value;
  } else if (ruleType === 'CONDITION') {
    payload.operator = subtype.value;
  }
  subtype.fields.forEach((field) => {
    payload[field.name] = normalizeSkeletonFieldOutput(field, normalizedState[field.name]);
  });
  return JSON.stringify(payload, null, 2);
}

export function parseRuleSkeletonState(ruleType: MappingRuleType, ruleConfig?: string): RuleSkeletonState {
  if (!ruleConfig) {
    return getDefaultRuleSkeletonState(ruleType);
  }
  try {
    const parsed = JSON.parse(ruleConfig) as Record<string, unknown>;
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      return getDefaultRuleSkeletonState(ruleType);
    }
    const config = getRuleSkeletonConfig(ruleType);
    const state: RuleSkeletonState = {};
    if (config.typeField) {
      state[config.typeField] = String(parsed[config.typeField] || config.subtypes[0].value);
    } else if (ruleType === 'CONDITION') {
      state.operator = String(parsed.operator || config.subtypes[0].value);
    }
    const subtype = getRuleSkeletonSubtype(ruleType, state);
    subtype.fields.forEach((field) => {
      state[field.name] = normalizeSkeletonFieldInput(field, parsed[field.name]);
    });
    return normalizeRuleSkeletonState(ruleType, state);
  } catch {
    return getDefaultRuleSkeletonState(ruleType);
  }
}

export function syncTemplateParamsWithRuleConfig(ruleConfig: string, currentParams: TemplateParam[], skeletonFields: RuleSkeletonField[] = []) {
  const inferredParams = inferTemplateParamsFromRuleConfig(ruleConfig, skeletonFields);
  const currentParamMap = new Map(currentParams.map((param) => [param.name, param]));
  return inferredParams.map((param) => ({
    ...param,
    ...currentParamMap.get(param.name),
    name: param.name,
    type: param.type,
    defaultStrategy: param.defaultStrategy,
    options: currentParamMap.get(param.name)?.options?.length ? currentParamMap.get(param.name)?.options : param.options,
  }));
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

export function inferTemplateParamsFromRuleConfig(ruleConfig?: string, skeletonFields: RuleSkeletonField[] = []): TemplateParam[] {
  if (!ruleConfig) {
    return [];
  }

  const paramNames = new Set<string>();
  const skeletonFieldMap = new Map(
    skeletonFields
      .map((field) => [normalizePlaceholderParamName(extractPlaceholderName(field.placeholder) || field.name), field] as const)
      .filter(([name]) => !!name),
  );
  const placeholderPattern = /\$\{([a-zA-Z_][\w]*)\}/g;
  let match = placeholderPattern.exec(ruleConfig);

  while (match) {
    paramNames.add(normalizePlaceholderParamName(match[1]));
    match = placeholderPattern.exec(ruleConfig);
  }

  return Array.from(paramNames).map((name) => ({
    name,
    label: getTemplateParamDisplayLabel({ name, label: skeletonFieldMap.get(name)?.label || '' }),
    type: TEMPLATE_PARAM_TYPE_BY_NAME[name] || getTemplateParamTypeFromSkeletonField(skeletonFieldMap.get(name)),
    required: true,
    defaultStrategy: name === 'sourceFieldPath' ? 'CURRENT_SOURCE_FIELD' : '',
    placeholder: getTemplateParamDisplayPlaceholder({ name, label: '' }),
    defaultValue: '',
    options: getDefaultOptions(name),
  }));
}

function getDefaultOptions(name: string) {
  if (name === 'roundingMode') {
    return ROUNDING_MODE_OPTIONS;
  }
  if (name === 'numberType') {
    return NUMBER_TYPE_OPTIONS;
  }
  return [];
}

function normalizePlaceholderParamName(name: string) {
  return name === 'leftPath' ? 'sourceFieldPath' : name;
}

function extractPlaceholderName(placeholder?: string) {
  const match = placeholder?.match(/^\$\{([a-zA-Z_][\w]*)}$/);
  return match?.[1] || '';
}

function getTemplateParamTypeFromSkeletonField(field?: RuleSkeletonField): TemplateParam['type'] {
  if (!field) {
    return 'TEXT';
  }
  if (field.component === 'tags') {
    return 'TEXT_ARRAY';
  }
  if (field.component === 'select') {
    return 'SELECT';
  }
  if (field.component === 'number') {
    return 'NUMBER';
  }
  if (field.component === 'textarea' && field.name === 'expression') {
    return 'EXPRESSION';
  }
  return 'TEXT';
}

function isMappingRuleType(ruleType?: string): ruleType is MappingRuleType {
  return RULE_TYPE_OPTIONS.some((item) => item.value === ruleType);
}

function defaultSkeletonFieldValue(field: RuleSkeletonField): RuleSkeletonValue {
  if (field.component === 'tags') {
    return field.placeholder ? [field.placeholder] : [];
  }
  if (field.component === 'select') {
    return field.placeholder || field.options?.[0]?.value || '';
  }
  return field.placeholder || '';
}

function normalizeSkeletonFieldInput(field: RuleSkeletonField, value: unknown): RuleSkeletonValue {
  if (field.component === 'tags') {
    if (Array.isArray(value)) {
      return value.map((item) => String(item));
    }
    return value === undefined || value === null || value === '' ? defaultSkeletonFieldValue(field) : [String(value)];
  }
  if (field.component === 'number') {
    if (typeof value === 'number') {
      return value;
    }
    return value === undefined || value === null || value === '' ? defaultSkeletonFieldValue(field) : Number(value);
  }
  return value === undefined || value === null || value === '' ? defaultSkeletonFieldValue(field) : String(value);
}

function normalizeSkeletonFieldOutput(field: RuleSkeletonField, value: RuleSkeletonValue): RuleSkeletonValue {
  if (field.component === 'tags') {
    return Array.isArray(value) ? value.filter((item) => item !== '') : [String(value)];
  }
  if (field.component === 'number' && typeof value === 'string' && value !== '') {
    return Number(value);
  }
  return value;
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
