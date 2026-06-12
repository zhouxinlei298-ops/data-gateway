<template>
  <div class="p-5 bg-white rounded-lg shadow-sm">
    <a-row v-if="transformEnabled" :gutter="16">
      <a-col :span="24">
        <a-space class="field-mapping-toolbar">
          <a-button type="primary" @click="openCreateModal">新增映射</a-button>
        </a-space>
      </a-col>
      <a-col :span="24">
        <PTable :scrollbar="true" :data="normalizedMappingList" :loading="loading" :config="tableConfig" @event="handleEvent" />
      </a-col>
    </a-row>
    <a-row v-else :gutter="16">
      <a-col :span="24">
        <div class="flex items-center justify-center h-32 bg-gray-50 rounded-lg">
          <a-typography-text type="secondary">{{ disabledMessage }}</a-typography-text>
        </div>
      </a-col>
    </a-row>

    <FieldMappingEditModal
      v-model:visible="editModalVisible"
      :model-value="editingRow"
      :source-fields="sourceFieldList"
      :target-fields="targetFieldList"
      :value-mapping-options="valueMappingOptions"
      :default-rules="defaultRules"
      :condition-rules="conditionRules"
      :compose-rules="composeRules"
      :type-conversion-rules="typeConversionRules"
      @save="handleSaveMapping"
    />
  </div>
</template>

<script lang="ts" setup>
  import { computed, onMounted, ref, watch } from 'vue';
  import { getById as getRequestById, list as listRequestFields } from '@/api/api-request-field';
  import { getById as getResponseById, list as listResponseFields } from '@/api/api-response-field';
  import { getByModelCode } from '@/api/api';
  import { list as valueMappingListApi } from '@/api/value-mapping';
  import { list as mappingRuleListApi, MappingRuleVO } from '@/api/mapping-rule';
  import useEventHandle from '@/hooks/eventHandler';
  import FieldMappingEditModal from './FieldMappingEditModal.vue';
  import { FieldMappingRow, FieldOption, normalizeFieldMapping, ValueMappingOption } from './fieldMappingUtils';

  const props = defineProps({
    mappingType: {
      type: String as PropType<'request' | 'response'>,
      required: true,
    },
    formModel: {
      type: Object as () => {
        requestTransform: boolean;
        requestFieldMappingList: FieldMappingRow[];
        responseTransform: boolean;
        responseFieldMappingList: FieldMappingRow[];
      },
      required: true,
    },
    modelCode: {
      type: String,
      default: '',
    },
    sourceAppId: {
      type: String,
      default: '',
    },
    targetAppId: {
      type: String,
      default: '',
    },
    tableConfig: {
      type: Object,
      required: true,
    },
  });

  const emit = defineEmits<{
    (event: 'addMapping', data: FieldMappingRow): void;
    (event: 'deleteMapping', row: FieldMappingRow): void;
  }>();

  const transformEnabled = computed(() => {
    return props.mappingType === 'request' ? props.formModel.requestTransform : props.formModel.responseTransform;
  });

  const mappingList = computed(() => {
    return props.mappingType === 'request' ? props.formModel.requestFieldMappingList : props.formModel.responseFieldMappingList;
  });

  const normalizedMappingList = computed(() => {
    return (mappingList.value || []).map((item) => normalizeFieldMapping(item, sourceFieldList.value, targetFieldList.value));
  });

  const disabledMessage = computed(() => {
    return props.mappingType === 'request'
      ? '请求转换开关未开启，不需要配置请求参数字段映射'
      : '响应转换开关未开启，不需要配置响应参数字段映射';
  });

  const getByIdApi = computed(() => {
    return props.mappingType === 'request' ? getRequestById : getResponseById;
  });

  const listApi = computed(() => {
    return props.mappingType === 'request' ? listRequestFields : listResponseFields;
  });

  const sourceFieldList = ref<FieldOption[]>([]);
  const targetFieldList = ref<FieldOption[]>([]);
  const valueMappingOptions = ref<ValueMappingOption[]>([]);
  const defaultRules = ref<MappingRuleVO[]>([]);
  const conditionRules = ref<MappingRuleVO[]>([]);
  const composeRules = ref<MappingRuleVO[]>([]);
  const typeConversionRules = ref<MappingRuleVO[]>([]);
  const editModalVisible = ref(false);
  const editingRow = ref<FieldMappingRow | null>(null);
  const loading = ref(false);

  const setSourceFieldDataSource = async (appId: string, modelCode: string) => {
    sourceFieldList.value = await loadFieldOptions(appId, modelCode);
  };

  const setTargetFieldDataSource = async (appId: string, modelCode: string) => {
    targetFieldList.value = await loadFieldOptions(appId, modelCode);
  };

  async function loadFieldOptions(appId: string, modelCode: string) {
    if (!appId || !modelCode) {
      return [];
    }

    try {
      loading.value = true;
      const result = await getByModelCode({ appId, modelCode });
      if (!result) {
        return [];
      }

      const response = await listApi.value({ apiId: result.id, status: true });
      return normalizeListResponse(response);
    } catch {
      return [];
    } finally {
      loading.value = false;
    }
  }

  function normalizeListResponse(response: any): FieldOption[] {
    if (Array.isArray(response)) {
      return response;
    }
    if (Array.isArray(response?.records)) {
      return response.records;
    }
    if (Array.isArray(response?.data)) {
      return response.data;
    }
    return [];
  }

  async function loadValueMappingOptions() {
    const response = await valueMappingListApi({ status: true });
    valueMappingOptions.value = normalizeListResponse(response) as ValueMappingOption[];
  }

  async function loadMappingRules() {
    const [defaultList, conditionList, composeList, typeConversionList] = await Promise.all([
      mappingRuleListApi({ ruleType: 'DEFAULT', status: true }),
      mappingRuleListApi({ ruleType: 'CONDITION', status: true }),
      mappingRuleListApi({ ruleType: 'COMPOSE', status: true }),
      mappingRuleListApi({ ruleType: 'TYPE_CONVERSION', status: true }),
    ]);

    defaultRules.value = normalizeListResponse(defaultList) as MappingRuleVO[];
    conditionRules.value = normalizeListResponse(conditionList) as MappingRuleVO[];
    composeRules.value = normalizeListResponse(composeList) as MappingRuleVO[];
    typeConversionRules.value = normalizeListResponse(typeConversionList) as MappingRuleVO[];
  }

  function openCreateModal() {
    editingRow.value = null;
    editModalVisible.value = true;
  }

  function openEditModal(row: FieldMappingRow) {
    editingRow.value = { ...row };
    editModalVisible.value = true;
  }

  async function hydrateFieldNames(row: FieldMappingRow) {
    if (!row.sourceFieldId && !row.targetFieldId) {
      return row;
    }

    const getById = getByIdApi.value;
    const [sourceField, targetField] = await Promise.all([
      row.sourceFieldId ? getById({ id: row.sourceFieldId }) : Promise.resolve(undefined),
      row.targetFieldId ? getById({ id: row.targetFieldId }) : Promise.resolve(undefined),
    ]);

    return normalizeFieldMapping(
      {
        ...row,
        sourceFieldCode: row.sourceFieldCode || sourceField?.fieldCode,
        sourceFieldName: row.sourceFieldName || sourceField?.fieldName,
        targetFieldCode: row.targetFieldCode || targetField?.fieldCode,
        targetFieldName: row.targetFieldName || targetField?.fieldName,
      },
      sourceFieldList.value,
      targetFieldList.value,
    );
  }

  async function handleSaveMapping(row: FieldMappingRow) {
    const normalized = await hydrateFieldNames(row);
    emit('addMapping', normalized);
  }

  function handleDeleteMapping(row: FieldMappingRow) {
    emit('deleteMapping', row);
  }

  const handleEvent = useEventHandle({
    add: openCreateModal,
    edit: openEditModal,
    delete: handleDeleteMapping,
  });

  watch(
    () => [props.sourceAppId, props.modelCode],
    ([appId, modelCode]) => {
      setSourceFieldDataSource(appId, modelCode);
    },
    { immediate: true },
  );

  watch(
    () => [props.targetAppId, props.modelCode],
    ([appId, modelCode]) => {
      setTargetFieldDataSource(appId, modelCode);
    },
    { immediate: true },
  );

  onMounted(() => {
    loadValueMappingOptions();
    loadMappingRules();
  });
</script>

<style scoped lang="less">
  .field-mapping-toolbar {
    display: flex;
    justify-content: flex-end;
    margin-bottom: 10px;
  }
</style>
