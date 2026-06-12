<template>
  <div style="padding: 10px 0 0 20px">
    <a-form
      ref="formRef"
      :model="formModel"
      :label-col-props="{ span: 6 }"
      :wrapper-col-props="{ span: 18 }"
      auto-label-width
      label-align="right"
    >
      <a-row :gutter="16">
        <a-col :span="12">
          <a-form-item field="type" label="模型类型:">
            <SelectDS v-model="formModel.type" :datasource="applicationTypeDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="code" label="模型编码:">
            <a-input v-model="formModel.code" placeholder="请输入模型编码" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="name" label="模型名称:">
            <a-input v-model="formModel.name" placeholder="请输入模型名称" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="version" label="版本号:" required>
            <a-input v-model="formModel.version" placeholder="请输入版本号" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="description" label="模型描述:">
            <a-textarea
              v-model="formModel.description"
              :max-length="4000"
              allow-clear
              show-word-limit
              :auto-size="{
                minRows: 1,
                maxRows: 4,
              }"
              placeholder="请输入模型描述"
            />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="status" label="状态" required>
            <a-switch v-model="formModel.status" :default-checked="true" type="round" />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>
  </div>
</template>

<script lang="ts" setup>
  import { update } from '@/api/api-model';
  import { dataSourceManager } from '@/utils/DataSourceManager';
  import { DatasourceConfig } from '@/types';

  const generateFormModel = () => {
    return {
      id: null,
      type: null,
      code: null,
      name: null,
      description: null,
      version: '1.0',
      status: true,
    };
  };

  const props = defineProps({
    visible: {
      type: Boolean,
      required: true,
      default: () => false,
    },
    data: {
      type: Object,
      required: false,
      default: () => {
        return {};
      },
    },
  });

  const formRef = ref();
  const formModel = ref<any>(generateFormModel());
  const loadData = async (data: object) => {
    formModel.value = data;
  };
  const applicationTypeDataSource = dataSourceManager.createHttpSource(
    {
      url: '/admin/dict/listByDataType',
      parameter: '{"dataType":"applicationType"}',
      method: 'get',
    } as DatasourceConfig,
    {},
  );

  const validateAndSubmit = async () => {
    const res = await formRef.value?.validate();
    if (res === undefined) {
      return update(formModel.value);
    }
    return false;
  };
  defineExpose({
    validateAndSubmit,
  });
  watchEffect(() => {
    // 在这里，你可以访问watchedValue的最新值
    if (props.visible) {
      loadData(props.data);
    }
  });
</script>

<style scoped lang="less"></style>
