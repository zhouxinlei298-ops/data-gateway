<template>
  <div style="padding: 10px 0 0 20px; height: 525px; overflow-y: auto">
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
          <a-form-item field="appId" label="所属应用:" required>
            <SelectDS v-model="formModel.appId" :datasource="applicationListDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="modelCode" label="接口模型:" required>
            <SelectDS v-model="formModel.modelCode" :datasource="modelFilterListDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="apiName" label="接口名称:" required>
            <a-input v-model="formModel.apiName" placeholder="请输入接口名称" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="apiPath" label="接口路径:" required>
            <a-input v-model="formModel.apiPath" placeholder="请输入接口路径" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="apiType" label="请求类型:" required>
            <SelectDS v-model="formModel.apiType" :datasource="apiTypeDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="rpcType" label="RPC类型:" required>
            <SelectDS v-model="formModel.rpcType" :datasource="rpcTypeDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="requestMethod" label="请求方法:" required>
            <SelectDS v-model="formModel.requestMethod" :datasource="requestMethodDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="requestFormat" label="请求格式:" required>
            <SelectDS v-model="formModel.requestFormat" :datasource="requestFormatDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="requestStructureDefinition" label="请求结构定义:" required>
            <SelectDS v-model="formModel.requestStructureDefinition" :datasource="requestStructureDefinitionDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="requestDataDefinition" label="请求数据定义:" required>
            <SelectDS v-model="formModel.requestDataDefinition" :datasource="requestSchemaDefinitionDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="responseStructureDefinition" label="响应结构定义:" required>
            <SelectDS v-model="formModel.responseStructureDefinition" :datasource="responseSchemaDefinitionDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="authType" label="认证类型:" required>
            <SelectDS v-model="formModel.authType" :datasource="authTypeDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="rateLimit" label="限流值（次/分钟）:" required>
            <Number v-model="formModel.rateLimit" placeholder="请输入限流值" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="requestExample" label="请求示例:">
            <a-textarea
              v-model="formModel.requestExample"
              :max-length="4000"
              allow-clear
              show-word-limit
              :auto-size="{
                minRows: 1,
                maxRows: 4,
              }"
            />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="responseExample" label="响应示例:">
            <a-textarea
              v-model="formModel.responseExample"
              :max-length="4000"
              allow-clear
              show-word-limit
              :auto-size="{
                minRows: 1,
                maxRows: 4,
              }"
            />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="description" label="接口描述:">
            <a-textarea
              v-model="formModel.description"
              :max-length="4000"
              allow-clear
              show-word-limit
              :auto-size="{
                minRows: 1,
                maxRows: 4,
              }"
            />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="requestIsEncrypted" label="请求数据类型" required>
            <SelectDS v-model="formModel.requestIsEncrypted" :datasource="encryptStatusDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="responseIsEncrypted" label="响应数据类型" required>
            <SelectDS v-model="formModel.responseIsEncrypted" :datasource="encryptStatusDataSource" />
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
  import { update } from '@/api/api';
  import { dataSourceManager } from '@/utils/DataSourceManager';
  import { DatasourceConfig } from '@/types';
  import generateApiInitFormModel from '@/types/ApiFormModel';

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
  const formModel = ref<any>(generateApiInitFormModel());

  // 定义所有数据源引用
  const applicationListDataSource = ref();
  const modelFilterListDataSource = ref();
  const apiTypeDataSource = ref();
  const rpcTypeDataSource = ref();
  const requestMethodDataSource = ref();
  const requestFormatDataSource = ref();
  const requestStructureDefinitionDataSource = ref();
  const requestSchemaDefinitionDataSource = ref();
  const responseSchemaDefinitionDataSource = ref();
  const authTypeDataSource = ref();
  const encryptStatusDataSource = ref();
  const createDataSources = () => {
    // 创建应用列表数据源
    applicationListDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/application/list',
        parameter: '{"status":"true"}',
        method: 'post',
      } as DatasourceConfig,
      {
        convert: '{"key":"appId","label":"appName","value":"appId"}',
      },
    );

    // 创建接口模型列表数据源
    modelFilterListDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/api-model/filterList',
        parameter: '{"status":"true"}',
        method: 'post',
      } as DatasourceConfig,
      {
        convert: '{"key":"id","label":"name","value":"code"}',
      },
    );

    // 创建apiType数据源
    apiTypeDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"apiType"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );

    // 创建rpcType数据源
    rpcTypeDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"rpcType"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );

    // 创建requestMethod数据源
    requestMethodDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"requestMethod"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );

    // 创建requestFormat数据源
    requestFormatDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"requestFormat"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );

    // 创建requestStructureDefinition数据源
    requestStructureDefinitionDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"requestStructureDefinition"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );

    // 创建requestSchemaDefinition数据源
    requestSchemaDefinitionDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"requestDataDefinition"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );

    // 创建responseSchemaDefinition数据源
    responseSchemaDefinitionDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"responseStructureDefinition"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );

    // 创建authType数据源
    authTypeDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"authType"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );

    // 创建encryptStatus数据源
    encryptStatusDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"encryptStatus"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );
  };

  const loadData = async (data: any) => {
    createDataSources();
    formModel.value = data;
    formModel.value.authType = `${data.authType}`;
  };

  const resetForm = () => {
    formRef.value?.resetFields();
    formRef.value?.clearValidate();
    formModel.value = generateApiInitFormModel();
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
    resetForm,
  });
  watchEffect(() => {
    // 在这里，你可以访问watchedValue的最新值
    if (props.visible) {
      loadData(props.data);
    }
  });
</script>

<style scoped lang="less">
  .general-card {
    border-radius: 4px;
    border: none;
    height: 460px;
    overflow-y: auto !important;
    & > .arco-card-header {
      height: auto;
      padding: 20px;
      border: none;
    }
    & > .arco-card-body {
      padding: 0 20px 0 20px;
    }
  }
</style>
