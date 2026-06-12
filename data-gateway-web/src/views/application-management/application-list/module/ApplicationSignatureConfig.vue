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
          <a-form-item field="signType" label="签名模式:" required>
            <SelectDS v-model="formModel.signType" :datasource="signTypeDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="signAlgorithm" label="签名算法:" required>
            <SelectDS v-model="formModel.signAlgorithm" :datasource="signAlgorithmDataSource" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="algorithmName" label="签名算法名称:">
            <a-input v-model="formModel.algorithmName" placeholder="请输入签名算法名称" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="appKey" label="访问密钥（AK）:" required>
            <a-input v-model="formModel.appKey" placeholder="请输入访问密钥（AK）" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="appSecret" label="秘密密钥（SK）:" required>
            <a-input v-model="formModel.appSecret" placeholder="请输入秘密密钥（SK）" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="verifySign" label="请求验签:">
            <a-checkbox v-model="formModel.verifySign" value="true">
              <a-typography-text type="secondary">
                请求是否需要验签
                <a-tooltip content="如果开启，则会对请求参数启用验签">
                  <icon-question-circle />
                </a-tooltip>
              </a-typography-text>
            </a-checkbox>
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="addSign" label="响应加签:">
            <a-checkbox v-model="formModel.addSign" value="true">
              <a-typography-text type="secondary">
                响应是否需要加签
                <a-tooltip content="如果开启，则会对响应数据启用加签">
                  <icon-question-circle />
                </a-tooltip>
              </a-typography-text>
            </a-checkbox>
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>
  </div>
</template>

<script lang="ts" setup>
  import { getSignatureByAppId, saveSignature, updateSignatureById } from '@/api/application';
  import { dataSourceManager } from '@/utils/DataSourceManager';
  import { DatasourceConfig } from '@/types';

  const generateFormModel = () => {
    return {
      id: null,
      appId: null,
      signType: null,
      signAlgorithm: null,
      appKey: null,
      appSecret: null,
      verifySign: false,
      addSign: false,
      algorithmName: null,
    };
  };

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
  const formModel = ref<any>(generateFormModel());
  const signTypeDataSource = ref();
  const signAlgorithmDataSource = ref();
  const loadData = async (appId: string) => {
    signTypeDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"signType"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );
    signAlgorithmDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"signAlgorithm"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );

    const data = await getSignatureByAppId({ appId });
    if (data !== null) {
      formModel.value = data;
    } else {
      formModel.value.appId = appId;
    }
  };
  const validateAndSubmit = async () => {
    const res = await formRef.value?.validate();
    if (res === undefined) {
      const submitData = formModel.value;
      return submitData.id !== null ? updateSignatureById(submitData) : saveSignature(submitData);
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
