<template>
  <a-modal
    :visible="visible"
    :width="modalStyle.width"
    :body-style="modalBodyStyle"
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
          <a-form-item field="templateCode" label="模板编码" required>
            <a-input v-model="formModel.templateCode" placeholder="请输入模板编码" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="templateName" label="模板名称" required>
            <a-input v-model="formModel.templateName" placeholder="请输入模板名称" />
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
          <a-form-item field="sort" label="排序">
            <a-input-number v-model="formModel.sort" :min="0" placeholder="请输入排序" />
          </a-form-item>
        </a-col>
        <a-col :span="24">
          <a-form-item field="status" label="状态" required>
            <a-switch v-model="formModel.status" type="round" />
          </a-form-item>
        </a-col>
        <a-col :span="24">
          <a-divider orientation="left">规则骨架</a-divider>
        </a-col>
        <a-col :span="12">
          <a-form-item :label="skeletonConfig.typeLabel || '规则结构'" required>
            <a-select :model-value="currentSubtype.value" placeholder="请选择规则结构" @change="handleSubtypeChange">
              <a-option v-for="item in skeletonConfig.subtypes" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <template v-if="currentSubtype.description" #help>{{ currentSubtype.description }}</template>
          </a-form-item>
        </a-col>
        <a-col v-for="field in currentSubtype.fields" :key="field.name" :span="field.component === 'textarea' ? 24 : 12">
          <a-form-item :label="field.label" required>
            <a-select
              v-if="field.component === 'select'"
              :model-value="String(skeletonState[field.name] || '')"
              placeholder="请选择"
              @update:model-value="updateSkeletonField(field.name, $event)"
            >
              <a-option v-if="field.placeholder" :value="field.placeholder">模板参数 {{ field.placeholder }}</a-option>
              <a-option v-for="item in field.options || []" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-select
              v-else-if="field.component === 'tags'"
              :model-value="getArraySkeletonValue(field.name)"
              multiple
              allow-create
              :placeholder="field.placeholder"
              @update:model-value="updateSkeletonField(field.name, $event)"
            />
            <a-input-number
              v-else-if="field.component === 'number'"
              :model-value="Number(skeletonState[field.name] || 0)"
              placeholder="请输入"
              @update:model-value="updateSkeletonField(field.name, $event)"
            />
            <a-textarea
              v-else-if="field.component === 'textarea'"
              :model-value="String(skeletonState[field.name] || '')"
              :auto-size="{ minRows: 2, maxRows: 4 }"
              :placeholder="field.placeholder"
              @update:model-value="updateSkeletonField(field.name, $event)"
            />
            <a-input
              v-else
              :model-value="String(skeletonState[field.name] || '')"
              allow-clear
              :placeholder="field.placeholder"
              @update:model-value="updateSkeletonField(field.name, $event)"
            />
            <template v-if="field.help" #help>{{ field.help }}</template>
          </a-form-item>
        </a-col>
        <a-col :span="24">
          <a-form-item field="ruleConfig" label="规则配置 JSON" required>
            <template #extra>
              <a-button size="mini" type="text" @click="formatRuleConfig">格式化</a-button>
            </template>
            <a-textarea
              v-model="formModel.ruleConfig"
              :auto-size="{ minRows: 5, maxRows: 8 }"
              readonly
              placeholder="规则配置由规则骨架自动生成"
            />
            <template #help>JSON 按后端规则类结构生成；需要参数的位置使用 ${参数名} 占位符，模板参数会自动跟随。</template>
          </a-form-item>
        </a-col>
        <a-col :span="24">
          <a-form-item label="模板参数">
            <template #extra>
              <a-button size="mini" type="text" @click="openPreviewModal">预览表单模板</a-button>
            </template>
            <TemplateParamsEditor v-model="templateParamsList" definition-mode schema-locked />
            <template #help>模板参数由规则骨架里的 ${参数名} 占位符生成；参数名和类型跟随骨架，标签、必填、提示、选项和默认策略可调整。</template>
          </a-form-item>
        </a-col>
        <a-col :span="24">
          <a-form-item field="remark" label="备注">
            <a-textarea v-model="formModel.remark" :auto-size="{ minRows: 2, maxRows: 4 }" placeholder="请输入备注" />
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
  import type { CSSProperties } from 'vue';
  import { listSkeletons, MappingRuleTemplateVO } from '@/api/mapping-rule-template';
  import {
    buildRuleConfigFromSkeleton,
    formatJson,
    getRuleSkeletonConfig,
    getRuleSkeletonSubtype,
    normalizeRuleSkeletonState,
    parseRuleSkeletonState,
    parseTemplateParams,
    RuleSkeletonState,
    RULE_TYPE_OPTIONS,
    setRuleSkeletonConfigs,
    syncTemplateParamsWithRuleConfig,
    TemplateParam,
    validateRulePayload,
    validateTemplateParamsList,
  } from '@/views/rule-management/mapping-rule-management/utils';
  import TemplateParamsEditor from '@/views/rule-management/mapping-rule-management/module/TemplateParamsEditor.vue';
  import TemplateParamsPreviewModal from '@/views/rule-management/mapping-rule-management/module/TemplateParamsPreviewModal.vue';

  const props = defineProps<{
    visible: boolean;
    title: string;
    data?: Partial<MappingRuleTemplateVO>;
  }>();

  const emit = defineEmits<{
    (event: 'update:visible', value: boolean): void;
    (event: 'save', value: MappingRuleTemplateVO): void;
  }>();

  const formModel = reactive<MappingRuleTemplateVO>({
    templateCode: '',
    templateName: '',
    ruleType: 'COMPOSE',
    ruleConfig: '',
    templateParams: '',
    sort: 0,
    status: true,
    remark: '',
  });
  const templateParamsList = ref<TemplateParam[]>([]);
  const previewVisible = ref(false);
  const skeletonLoaded = ref(false);
  const skeletonState = reactive<RuleSkeletonState>({});
  const modalStyle = {
    width: 'min(980px, calc(100vw - 32px))',
  };
  const modalBodyStyle: CSSProperties = {
    maxHeight: 'calc(80vh - 120px)',
    overflowY: 'auto',
  };
  const skeletonConfig = computed(() => getRuleSkeletonConfig(formModel.ruleType));
  const currentSubtype = computed(() => getRuleSkeletonSubtype(formModel.ruleType, skeletonState));
  const currentSkeletonFields = computed(() => currentSubtype.value.fields || []);

  async function ensureSkeletonsLoaded() {
    if (skeletonLoaded.value) {
      return;
    }
    try {
      const skeletons = await listSkeletons();
      setRuleSkeletonConfigs(skeletons);
    } catch {
      setRuleSkeletonConfigs();
    } finally {
      skeletonLoaded.value = true;
    }
  }

  function resetForm() {
    Object.assign(formModel, {
      id: props.data?.id,
      templateCode: props.data?.templateCode || '',
      templateName: props.data?.templateName || '',
      ruleType: props.data?.ruleType || 'COMPOSE',
      ruleConfig: props.data?.ruleConfig || '',
      templateParams: props.data?.templateParams || '',
      sort: props.data?.sort ?? 0,
      status: props.data?.status ?? true,
      remark: props.data?.remark || '',
    });

    resetSkeletonState(parseRuleSkeletonState(formModel.ruleType, formModel.ruleConfig));
    rebuildRuleConfig(false);
    try {
      templateParamsList.value = parseTemplateParams(formModel.templateParams);
    } catch {
      templateParamsList.value = [];
    }
    syncTemplateParams();
  }

  function handleRuleTypeChange() {
    resetSkeletonState(parseRuleSkeletonState(formModel.ruleType));
    rebuildRuleConfig();
  }

  function handleSubtypeChange(value: string) {
    const nextState = { ...skeletonState };
    if (skeletonConfig.value.typeField) {
      nextState[skeletonConfig.value.typeField] = value;
    } else {
      nextState.operator = value;
    }
    resetSkeletonState(normalizeRuleSkeletonState(formModel.ruleType, nextState));
    rebuildRuleConfig();
  }

  function updateSkeletonField(name: string, value: unknown) {
    skeletonState[name] = value as RuleSkeletonState[string];
    rebuildRuleConfig();
  }

  function getArraySkeletonValue(name: string) {
    const value = skeletonState[name];
    return Array.isArray(value) ? value : value ? [String(value)] : [];
  }

  function resetSkeletonState(nextState: RuleSkeletonState) {
    Object.keys(skeletonState).forEach((key) => delete skeletonState[key]);
    Object.assign(skeletonState, nextState);
  }

  function rebuildRuleConfig(shouldSyncParams = true) {
    formModel.ruleConfig = buildRuleConfigFromSkeleton(formModel.ruleType, skeletonState);
    if (shouldSyncParams) {
      syncTemplateParams();
    }
  }

  function syncTemplateParams() {
    templateParamsList.value = syncTemplateParamsWithRuleConfig(formModel.ruleConfig, templateParamsList.value, currentSkeletonFields.value);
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
    const payload: MappingRuleTemplateVO = {
      ...formModel,
      templateParams: JSON.stringify(templateParamsList.value, null, 2),
    };
    const error = validateRulePayload({
      ruleCode: payload.templateCode,
      ruleName: payload.templateName,
      ruleType: payload.ruleType,
      ruleConfig: payload.ruleConfig,
      templateParams: payload.templateParams,
      status: payload.status,
    });
    if (error) {
      Message.warning(error.replace('规则编码', '模板编码').replace('规则名称', '模板名称'));
      return;
    }
    payload.ruleConfig = formatJson(payload.ruleConfig);
    emit('save', payload);
    emit('update:visible', false);
  }

  watch(
    () => props.visible,
    async (visible) => {
      if (visible) {
        await ensureSkeletonsLoaded();
        resetForm();
      }
    },
    { immediate: true },
  );
</script>
