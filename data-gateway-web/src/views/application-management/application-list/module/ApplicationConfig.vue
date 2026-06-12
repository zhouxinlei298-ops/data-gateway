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
          <a-form-item field="appId" label="应用ID:">
            <a-input v-model="formModel.appId" placeholder="请输入应用ID" disabled />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="appType" label="应用类型:">
            <a-input v-model="formModel.appTypeName" placeholder="请输入应用类型" disabled />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="appName" label="应用名称:">
            <a-input v-model="formModel.appName" placeholder="请输入应用名称" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="rpcType" label="RPC类型:" required>
            <SelectDS v-model="formModel.rpcType" :datasource="rpcTypeDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="endpoint" label="端点URL:">
            <a-input v-model="formModel.endpoint" placeholder="请输入端点URL" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="description" label="应用描述:">
            <a-textarea
              v-model="formModel.description"
              :max-length="4000"
              allow-clear
              show-word-limit
              :auto-size="{
                minRows: 1,
                maxRows: 4,
              }"
              placeholder="请输入应用简介"
            />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>
  </div>
</template>

<script lang="ts" setup>
  import { update, getByAppId } from '@/api/application';
  import { dataSourceManager } from '@/utils/DataSourceManager';
  import { DatasourceConfig } from '@/types';

  const props = defineProps({
    visible: {
      type: Boolean,
      required: true,
      default: () => false,
    },
    data: {
      type: String,
      required: false,
      default: () => {
        return '';
      },
    },
  });

  const formRef = ref();
  const formModel = ref<any>({
    id: null,
    appId: null,
    appType: '',
    appName: '',
    description: '',
    endpoint: '',
    rpcType: '',
    status: true,
  });
  const rpcTypeDataSource = ref();
  const loadData = async (appId: string) => {
    if (appId === '') return;
    rpcTypeDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"rpcType"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );
    formModel.value = await getByAppId({ appId });
  };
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
