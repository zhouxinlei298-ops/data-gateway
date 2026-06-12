<template>
  <a-modal
    :visible="visible"
    width="980px"
    title-align="start"
    :title="title"
    ok-text="确定"
    cancel-text="关闭"
    unmount-on-close
    @ok="handleOk"
    @cancel="emit('update:visible', false)"
  >
    <a-form :model="formModel" layout="vertical">
      <a-row :gutter="16">
        <a-col :span="12">
          <a-form-item field="ruleCode" label="规则编码" required>
            <a-input v-model="formModel.ruleCode" placeholder="请输入规则编码" @blur="handleRuleCodeBlur" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="ruleName" label="规则名称" required>
            <a-input v-model="formModel.ruleName" placeholder="请输入规则名称" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="ruleType" label="规则类型" required>
            <a-select v-model="formModel.ruleType" placeholder="请选择规则类型" @change="handleRuleTypeChange">
              <a-option v-for="item in RULE_TYPE_OPTIONS" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="templateCode" label="规则模板">
            <a-select
              v-model="selectedTemplateCode"
              allow-clear
              :loading="templateLoading"
              placeholder="请选择规则模板"
              @change="handleTemplateChange"
            >
              <a-option v-for="item in currentRuleTemplates" :key="item.templateCode" :value="item.templateCode">
                {{ item.templateName }}
              </a-option>
            </a-select>
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="status" label="状态" required>
            <a-switch v-model="formModel.status" type="round" />
          </a-form-item>
        </a-col>
        <a-col :span="24">
          <a-form-item field="ruleConfig" label="规则配置 JSON" required>
            <template #extra>
              <a-button size="mini" type="text" @click="insertRuleConfigTemplate">插入模板</a-button>
              <a-button size="mini" type="text" @click="formatRuleConfig">格式化</a-button>
            </template>
            <a-textarea
              v-model="formModel.ruleConfig"
              :auto-size="{ minRows: 5, maxRows: 8 }"
              readonly
              placeholder="请点击插入模板生成规则配置"
            />
            <template #help>规则配置由模板生成，不支持手工编辑；模板中的 ${参数名} 会用于生成可配置参数。</template>
          </a-form-item>
        </a-col>
        <a-col :span="24">
          <a-form-item label="模板参数">
            <template #extra>
              <a-button size="mini" type="text" @click="insertTemplateParams">插入/推断参数模板</a-button>
              <a-button size="mini" type="text" @click="openPreviewModal">预览表单模板</a-button>
            </template>
            <TemplateParamsEditor v-model="templateParamsList" />
            <template #help> 模板参数由规则编码或规则配置里的 ${参数名} 生成，之后可调整类型、标签、必填、提示和下拉选项。 </template>
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>
    <TemplateParamsPreviewModal v-model:visible="previewVisible" :params="templateParamsList" />
  </a-modal>
</template>

<script setup lang="ts">
  import { Message } from '@arco-design/web-vue';
  import { computed, reactive, ref, watch } from 'vue';
  import { MappingRulePayload } from '@/api/mapping-rule';
  import { list as listRuleTemplates, MappingRuleTemplateVO } from '@/api/mapping-rule-template';
  import {
    formatJson,
    inferTemplateParamsFromRuleConfig,
    MAPPING_RULE_TEMPLATES,
    MappingRuleTemplate,
    parseTemplateParams,
    RULE_CONFIG_CODE_TEMPLATES,
    RULE_CONFIG_TEMPLATES,
    RULE_TYPE_OPTIONS,
    TEMPLATE_PARAMS_TEMPLATES,
    TemplateParam,
    validateRulePayload,
    validateTemplateParamsList,
  } from '../utils';
  import TemplateParamsEditor from './TemplateParamsEditor.vue';
  import TemplateParamsPreviewModal from './TemplateParamsPreviewModal.vue';

  const props = defineProps<{
    visible: boolean;
    title: string;
    data?: Partial<MappingRulePayload>;
  }>();

  const emit = defineEmits<{
    (event: 'update:visible', value: boolean): void;
    (event: 'save', value: MappingRulePayload): void;
  }>();

  const formModel = reactive<MappingRulePayload>({
    ruleCode: '',
    ruleName: '',
    ruleType: 'COMPOSE',
    ruleConfig: '',
    templateParams: '',
    status: true,
  });

  const templateParamsList = ref<TemplateParam[]>([]);
  const previewVisible = ref(false);
  const selectedTemplateCode = ref<string>();
  const templateLoading = ref(false);
  const remoteRuleTemplates = ref<MappingRuleTemplate[]>([]);
  const fallbackRuleTemplates = computed(() => MAPPING_RULE_TEMPLATES[formModel.ruleType] || []);
  const currentRuleTemplates = computed(() => (remoteRuleTemplates.value.length > 0 ? remoteRuleTemplates.value : fallbackRuleTemplates.value));

  function cloneTemplateParams(template: MappingRuleTemplate) {
    return template.templateParams.map((item) => ({ ...item, options: item.options ? [...item.options] : [] }));
  }

  function parseRemoteTemplate(template: MappingRuleTemplateVO): MappingRuleTemplate {
    return {
      id: template.id,
      templateCode: template.templateCode,
      templateName: template.templateName,
      ruleType: template.ruleType,
      ruleConfig: template.ruleConfig,
      templateParams: parseTemplateParams(template.templateParams),
    };
  }

  async function loadRuleTemplates(ruleType = formModel.ruleType) {
    templateLoading.value = true;
    try {
      const templates = await listRuleTemplates({ ruleType, status: true });
      remoteRuleTemplates.value = templates.map(parseRemoteTemplate);
      syncSelectedTemplate();
    } catch {
      remoteRuleTemplates.value = [];
      syncSelectedTemplate();
    } finally {
      templateLoading.value = false;
    }
  }

  function findTemplateByCode(templateCode?: string) {
    return currentRuleTemplates.value.find((item) => item.templateCode === templateCode);
  }

  function isSameId(left?: number | string, right?: number | string) {
    return left !== undefined && right !== undefined && String(left) === String(right);
  }

  function syncSelectedTemplate() {
    if (formModel.sourceTemplateId) {
      selectedTemplateCode.value = currentRuleTemplates.value.find((item) => isSameId(item.id, formModel.sourceTemplateId))?.templateCode;
      if (selectedTemplateCode.value) {
        return;
      }
    }
    selectedTemplateCode.value = findTemplateByCode(formModel.ruleCode)?.templateCode;
  }

  function applyRuleTemplate(template: MappingRuleTemplate) {
    selectedTemplateCode.value = template.templateCode;
    formModel.sourceTemplateId = template.id;
    if (!formModel.ruleCode) {
      formModel.ruleCode = template.templateCode;
    }
    formModel.ruleName = template.templateName;
    formModel.ruleType = template.ruleType;
    formModel.ruleConfig = template.ruleConfig;
    templateParamsList.value = cloneTemplateParams(template);
  }

  function resetForm() {
    Object.assign(formModel, {
      id: props.data?.id,
      ruleCode: props.data?.ruleCode || '',
      ruleName: props.data?.ruleName || '',
      ruleType: props.data?.ruleType || 'COMPOSE',
      sourceTemplateId: props.data?.sourceTemplateId,
      ruleConfig: props.data?.ruleConfig || '',
      templateParams: props.data?.templateParams || '',
      status: props.data?.status ?? true,
    });

    try {
      templateParamsList.value = parseTemplateParams(formModel.templateParams);
    } catch {
      templateParamsList.value = [];
    }
    syncSelectedTemplate();
  }

  function handleRuleTypeChange() {
    selectedTemplateCode.value = undefined;
    formModel.sourceTemplateId = undefined;
    remoteRuleTemplates.value = [];
    formModel.ruleCode = '';
    formModel.ruleName = '';
    formModel.ruleConfig = '';
    templateParamsList.value = [];
    loadRuleTemplates();
  }

  function handleTemplateChange(value: string) {
    if (!value) {
      formModel.sourceTemplateId = undefined;
      selectedTemplateCode.value = undefined;
      return;
    }
    const template = findTemplateByCode(value);
    if (template) {
      applyRuleTemplate(template);
    }
  }

  function insertRuleConfigTemplate() {
    const template = findTemplateByCode(selectedTemplateCode.value || formModel.ruleCode);
    formModel.ruleConfig =
      template?.ruleConfig || RULE_CONFIG_CODE_TEMPLATES[formModel.ruleCode] || RULE_CONFIG_TEMPLATES[formModel.ruleType];
  }

  function insertTemplateParams() {
    const template = findTemplateByCode(selectedTemplateCode.value || formModel.ruleCode);
    if (template) {
      applyRuleTemplate(template);
      return;
    }

    const preset = TEMPLATE_PARAMS_TEMPLATES[formModel.ruleCode];
    if (preset) {
      templateParamsList.value = preset.map((item) => ({ ...item, options: item.options ? [...item.options] : [] }));
      return;
    }

    const inferredParams = inferTemplateParamsFromRuleConfig(formModel.ruleConfig);
    if (inferredParams.length === 0) {
      Message.warning('未找到内置模板，也未在规则配置中找到 ${参数名} 占位符');
      return;
    }

    templateParamsList.value = inferredParams;
    Message.info('已根据规则配置中的占位符生成参数模板');
  }

  function handleRuleCodeBlur() {
    if (!formModel.ruleConfig) {
      insertRuleConfigTemplate();
    }
    if (templateParamsList.value.length === 0) {
      const template = findTemplateByCode(formModel.ruleCode);
      if (template) {
        applyRuleTemplate(template);
      } else if (TEMPLATE_PARAMS_TEMPLATES[formModel.ruleCode]) {
        insertTemplateParams();
      }
    }
  }

  function formatRuleConfig() {
    try {
      formModel.ruleConfig = formatJson(formModel.ruleConfig);
    } catch {
      Message.warning('规则配置不是合法 JSON');
    }
  }

  function openPreviewModal() {
    const error = validateTemplateParamsList(templateParamsList.value);
    if (error) {
      Message.warning(error);
      return;
    }
    previewVisible.value = true;
  }

  function handleOk() {
    const payload: MappingRulePayload = {
      ...formModel,
      templateParams: JSON.stringify(templateParamsList.value, null, 2),
    };

    const error = validateRulePayload(payload);
    if (error) {
      Message.warning(error);
      return;
    }

    payload.ruleConfig = formatJson(payload.ruleConfig);
    emit('save', payload);
    emit('update:visible', false);
  }

  watch(
    () => props.visible,
    (visible) => {
      if (visible) {
        resetForm();
        loadRuleTemplates();
      }
    },
  );
</script>
