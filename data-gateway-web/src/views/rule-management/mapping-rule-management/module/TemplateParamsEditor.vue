<template>
  <div class="template-params-editor">
    <div v-if="definitionMode && !schemaLocked" class="template-params-editor__toolbar">
      <a-button size="mini" type="outline" @click="addParam">新增参数</a-button>
    </div>
    <a-table :data="modelValue" :pagination="false" size="small" row-key="name">
      <template #columns>
        <a-table-column title="参数名" data-index="name" :width="160">
          <template #cell="{ record, rowIndex }">
            <a-input
              v-if="definitionMode && !schemaLocked"
              :model-value="record.name"
              placeholder="参数名"
              @update:model-value="updateParam(rowIndex, 'name', $event)"
            />
            <a-typography-text v-else>{{ record.name }}</a-typography-text>
          </template>
        </a-table-column>
        <a-table-column title="标签" data-index="label" :width="160">
          <template #cell="{ record, rowIndex }">
            <a-input :model-value="record.label" @update:model-value="updateParam(rowIndex, 'label', $event)" />
          </template>
        </a-table-column>
        <a-table-column title="类型" data-index="type" :width="180">
          <template #cell="{ record, rowIndex }">
            <a-select
              v-if="definitionMode && !schemaLocked"
              :model-value="record.type"
              placeholder="请选择类型"
              @update:model-value="updateParam(rowIndex, 'type', $event)"
            >
              <a-option v-for="item in TEMPLATE_PARAM_TYPE_OPTIONS" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-typography-text v-else>{{ getTemplateParamTypeLabel(record.type) }}</a-typography-text>
          </template>
        </a-table-column>
        <a-table-column title="必填" data-index="required" :width="90" align="center">
          <template #cell="{ record, rowIndex }">
            <a-switch :model-value="record.required" @update:model-value="updateParam(rowIndex, 'required', $event)" />
          </template>
        </a-table-column>
        <a-table-column title="占位提示" data-index="placeholder" :width="180">
          <template #cell="{ record, rowIndex }">
            <a-input :model-value="record.placeholder" @update:model-value="updateParam(rowIndex, 'placeholder', $event)" />
          </template>
        </a-table-column>
        <a-table-column title="默认值" data-index="defaultValue" :width="160">
          <template #cell="{ record, rowIndex }">
            <a-input :model-value="formatDefaultValue(record.defaultValue)" @update:model-value="updateDefaultValue(rowIndex, $event)" />
          </template>
        </a-table-column>
        <a-table-column title="选项 JSON" data-index="options" :width="260">
          <template #cell="{ record, rowIndex }">
            <a-textarea
              :model-value="formatOptions(record.options)"
              :disabled="record.type !== 'SELECT'"
              :auto-size="{ minRows: 1, maxRows: 3 }"
              placeholder='[{"label":"四舍五入","value":"HALF_UP"}]'
              @update:model-value="updateOptions(rowIndex, $event)"
            />
          </template>
        </a-table-column>
        <a-table-column title="默认策略" data-index="defaultStrategy" :width="160">
          <template #cell="{ record, rowIndex }">
            <a-select
              v-if="supportsDefaultStrategy(record)"
              :model-value="record.defaultStrategy || ''"
              allow-clear
              @update:model-value="updateParam(rowIndex, 'defaultStrategy', $event)"
            >
              <a-option v-for="item in DEFAULT_STRATEGY_OPTIONS" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <a-typography-text v-else>-</a-typography-text>
          </template>
        </a-table-column>
      </template>
    </a-table>
  </div>
</template>

<script setup lang="ts">
  import { watch } from 'vue';
  import { DEFAULT_STRATEGY_OPTIONS, TEMPLATE_PARAM_TYPE_OPTIONS, TemplateParam } from '../utils';

  const props = defineProps<{
    modelValue: TemplateParam[];
    definitionMode?: boolean;
    schemaLocked?: boolean;
  }>();

  const emit = defineEmits<{
    (event: 'update:modelValue', value: TemplateParam[]): void;
  }>();

  function updateParam(index: number, key: keyof TemplateParam, value: unknown) {
    const next = props.modelValue.map((item, currentIndex) => {
      if (currentIndex !== index) {
        return item;
      }
      return {
        ...item,
        [key]: normalizeParamValue(key, value),
      };
    });
    emit('update:modelValue', next);
  }

  function normalizeParamValue(key: keyof TemplateParam, value: unknown) {
    if (key === 'defaultStrategy') {
      return value === 'CURRENT_SOURCE_FIELD' ? 'CURRENT_SOURCE_FIELD' : '';
    }
    return value;
  }

  function addParam() {
    emit('update:modelValue', [
      ...props.modelValue,
      {
        name: '',
        label: '',
        type: 'TEXT',
        required: true,
        defaultStrategy: '',
        placeholder: '',
        defaultValue: '',
        options: [],
      },
    ]);
  }

  function getTemplateParamTypeLabel(type: TemplateParam['type']) {
    return TEMPLATE_PARAM_TYPE_OPTIONS.find((item) => item.value === type)?.label || type || '';
  }

  function supportsDefaultStrategy(param: TemplateParam) {
    return param.type === 'SOURCE_FIELD_PATH';
  }

  function formatDefaultValue(value: TemplateParam['defaultValue']) {
    if (Array.isArray(value)) {
      return value.join(',');
    }
    return value === undefined || value === null ? '' : String(value);
  }

  function updateDefaultValue(index: number, value: string) {
    updateParam(index, 'defaultValue', value);
  }

  function formatOptions(options: TemplateParam['options']) {
    if (!options || options.length === 0) {
      return '';
    }
    return JSON.stringify(options);
  }

  function updateOptions(index: number, value: string) {
    if (!value) {
      updateParam(index, 'options', []);
      return;
    }

    try {
      const parsed = JSON.parse(value);
      updateParam(index, 'options', Array.isArray(parsed) ? parsed : []);
    } catch {
      updateParam(index, 'options', []);
    }
  }

  watch(
    () => props.modelValue,
    (params) => {
      const next: TemplateParam[] = params.map((item) => (supportsDefaultStrategy(item) ? item : { ...item, defaultStrategy: '' as const }));
      const changed = next.some((item, index) => item.defaultStrategy !== params[index]?.defaultStrategy);
      if (changed) {
        emit('update:modelValue', next);
      }
    },
    { immediate: true, deep: true },
  );
</script>

<style scoped lang="less">
  .template-params-editor {
    width: 100%;

    &__toolbar {
      display: flex;
      justify-content: flex-end;
      margin-bottom: 8px;
    }
  }
</style>
