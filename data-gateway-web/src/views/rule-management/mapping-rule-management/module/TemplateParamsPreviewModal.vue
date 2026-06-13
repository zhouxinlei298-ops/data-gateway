<template>
  <a-modal
    :visible="visible"
    width="680px"
    title="表单模板预览"
    title-align="start"
    ok-text="关闭"
    :hide-cancel="true"
    unmount-on-close
    @ok="emit('update:visible', false)"
    @cancel="emit('update:visible', false)"
  >
    <a-empty v-if="params.length === 0" description="暂无模板参数" />
    <a-form v-else :model="previewModel" layout="vertical">
      <a-form-item v-for="param in params" :key="param.name" :label="getParamLabel(param)" :required="param.required">
        <a-select
          v-if="param.type === 'SOURCE_FIELD_PATHS'"
          v-model="previewModel[param.name]"
          multiple
          allow-clear
          allow-search
          :placeholder="getParamPlaceholder(param)"
        >
          <a-option v-for="item in sampleSourceFieldOptions" :key="item.value" :value="item.value">
            {{ item.label }}
          </a-option>
        </a-select>
        <a-select
          v-else-if="param.type === 'SOURCE_FIELD_PATH'"
          v-model="previewModel[param.name]"
          allow-clear
          allow-search
          :placeholder="getParamPlaceholder(param)"
        >
          <a-option v-for="item in sampleSourceFieldOptions" :key="item.value" :value="item.value">
            {{ item.label }}
          </a-option>
        </a-select>
        <a-input-number v-else-if="param.type === 'NUMBER'" v-model="previewModel[param.name]" :placeholder="getParamPlaceholder(param)" />
        <a-select
          v-else-if="param.type === 'SELECT'"
          v-model="previewModel[param.name]"
          allow-clear
          :placeholder="getParamPlaceholder(param)"
        >
          <a-option v-for="item in param.options || []" :key="item.value" :value="item.value">
            {{ item.label }}
          </a-option>
        </a-select>
        <a-select
          v-else-if="param.type === 'TEXT_ARRAY'"
          v-model="previewModel[param.name]"
          multiple
          allow-create
          :placeholder="getParamPlaceholder(param)"
        />
        <a-textarea
          v-else-if="param.type === 'EXPRESSION'"
          :model-value="getStringValue(param.name)"
          :auto-size="{ minRows: 3, maxRows: 5 }"
          :placeholder="getParamPlaceholder(param)"
          @update:model-value="updateStringValue(param.name, $event)"
        />
        <a-input
          v-else
          :model-value="getStringValue(param.name)"
          allow-clear
          :placeholder="getParamPlaceholder(param)"
          @update:model-value="updateStringValue(param.name, $event)"
        />
      </a-form-item>
    </a-form>
  </a-modal>
</template>

<script setup lang="ts">
  import { reactive, watch } from 'vue';
  import { TemplateParam } from '../utils';

  const props = defineProps<{
    visible: boolean;
    params: TemplateParam[];
  }>();

  const emit = defineEmits<{
    (event: 'update:visible', value: boolean): void;
  }>();

  const previewModel = reactive<Record<string, unknown>>({});
  const sampleSourceFieldOptions = [
    { label: '订单号 /orderNo', value: '/orderNo' },
    { label: '文件名称 /files/fileName', value: '/files/fileName' },
    { label: '文件地址 /files/fileUrl', value: '/files/fileUrl' },
  ];

  function getParamLabel(param: TemplateParam) {
    return param.label || param.name;
  }

  function getParamPlaceholder(param: TemplateParam) {
    return param.placeholder || `请输入${getParamLabel(param)}`;
  }

  function getDefaultPreviewValue(param: TemplateParam) {
    if (param.defaultValue !== undefined) {
      return param.defaultValue;
    }
    if (param.type === 'SOURCE_FIELD_PATHS' || param.type === 'TEXT_ARRAY') {
      return [];
    }
    return undefined;
  }

  function getStringValue(name: string) {
    const value = previewModel[name];
    return value === undefined || value === null ? '' : String(value);
  }

  function updateStringValue(name: string, value: string) {
    previewModel[name] = value;
  }

  function resetPreviewModel() {
    Object.keys(previewModel).forEach((key) => {
      delete previewModel[key];
    });
    props.params.forEach((param) => {
      if (param.name) {
        previewModel[param.name] = getDefaultPreviewValue(param);
      }
    });
  }

  watch(
    () => props.visible,
    (visible) => {
      if (visible) {
        resetPreviewModel();
      }
    },
  );
</script>
