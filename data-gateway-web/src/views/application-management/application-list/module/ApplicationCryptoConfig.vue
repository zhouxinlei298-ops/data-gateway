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
          <a-form-item field="cryptoType" label="加密类型:">
            <SelectDS v-model="formModel.cryptoType" :datasource="cryptoTypeDataSource" />
          </a-form-item>
        </a-col>
        <a-col v-if="formModel.cryptoType === 'SM4'" :span="12">
          <a-form-item field="algorithmName" label="算法名称:">
            <a-input v-model="formModel.algorithmName" placeholder="请输入算法名称" />
          </a-form-item>
        </a-col>
        <a-col v-if="formModel.cryptoType === 'SM4'" :span="12">
          <a-form-item field="cryptoKey" label="加密key:">
            <a-input v-model="formModel.cryptoKey" placeholder="请输入加密key" />
          </a-form-item>
        </a-col>
        <a-col v-if="formModel.cryptoType === 'SM4'" :span="12">
          <a-form-item field="cryptoIv" label="加密向量:" required>
            <a-input v-model="formModel.cryptoIv" placeholder="请输入加密向量" />
          </a-form-item>
        </a-col>
        <a-col v-if="formModel.cryptoType === 'RSA'" :span="12">
          <a-form-item field="publicKey" label="公钥:">
            <a-input v-model="formModel.publicKey" placeholder="请输入公钥" />
          </a-form-item>
        </a-col>
        <a-col v-if="formModel.cryptoType === 'RSA'" :span="12">
          <a-form-item field="privateKey" label="私钥:" required>
            <a-input v-model="formModel.privateKey" placeholder="请输入私钥" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item field="keyExpireTime" label="密钥过期时间:">
            <a-date-picker
              v-model="formModel.keyExpireTime"
              style="width: 100%"
              format="YYYY-MM-DD HH:mm:ss"
              value-format="YYYY-MM-DD HH:mm:ss"
            />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>
  </div>
</template>

<script lang="ts" setup>
  import { getCryptoByAppId, saveCrypto, updateCryptoById } from '@/api/application';
  import { dataSourceManager } from '@/utils/DataSourceManager';
  import { DatasourceConfig } from '@/types';

  const generateFormModel = () => {
    return {
      id: null,
      appId: null,
      cryptoType: 'SM4',
      algorithmName: 'SM4/CTR/PKCS5PADDING',
      cryptoKey: null,
      cryptoIv: null,
      publicKey: null,
      privateKey: null,
      keyExpireTime: null,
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
  const cryptoTypeDataSource = ref();
  const loadData = async (appId: string) => {
    const result = await getCryptoByAppId({ appId });
    if (result !== null) {
      formModel.value = result;
    }
    formModel.value.appId = appId;
    cryptoTypeDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"cryptoType"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );
  };
  const changeCryptoType = async (data: string) => {
    if (data === 'SM4') {
      formModel.value.publicKey = '';
      formModel.value.privateKey = '';
    } else if (data === 'RSA') {
      formModel.value.algorithmName = '';
      formModel.value.cryptoKey = '';
      formModel.value.cryptoIv = '';
    } else if (data === 'AES') {
      formModel.value.algorithmName = '';
      formModel.value.publicKey = '';
      formModel.value.privateKey = '';
    }
  };
  const validateAndSubmit = async () => {
    const res = await formRef.value?.validate();
    if (res === undefined) {
      const submitData = formModel.value;
      return submitData.id !== null ? updateCryptoById(submitData) : saveCrypto(submitData);
    }
    return false;
  };
  defineExpose({
    validateAndSubmit,
  });
  watch(
    () => formModel.value.cryptoType,
    (newValue) => {
      changeCryptoType(newValue);
    },
    {
      deep: true,
      immediate: true,
    },
  );
  watchEffect(() => {
    // 在这里，你可以访问watchedValue的最新值
    if (props.visible) {
      loadData(props.data);
    }
  });
</script>
