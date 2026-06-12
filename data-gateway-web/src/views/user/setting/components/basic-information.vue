<template>
  <a-form ref="formRef" :model="formData" class="form" :label-col-props="{ span: 8 }" :wrapper-col-props="{ span: 16 }">
    <a-form-item
      field="email"
      :label="translate('userSetting.basicInfo.form.label.name')"
      :rules="[
        {
          required: true,
          message: translate('userSetting.form.error.name.required'),
        },
      ]"
    >
      <a-input v-model="formData.name" :placeholder="translate('userSetting.basicInfo.placeholder.name')" />
    </a-form-item>
    <a-form-item
      field="email"
      :label="translate('userSetting.basicInfo.form.label.email')"
      :rules="[
        {
          required: true,
          message: translate('userSetting.form.error.email.required'),
        },
      ]"
    >
      <a-input v-model="formData.email" :placeholder="translate('userSetting.basicInfo.placeholder.email')" />
    </a-form-item>
    <a-form-item
      field="nickname"
      :label="translate('userSetting.basicInfo.form.label.nickname')"
      :rules="[
        {
          required: true,
          message: translate('userSetting.form.error.nickname.required'),
        },
      ]"
    >
      <a-input v-model="formData.nickname" :placeholder="translate('userSetting.basicInfo.placeholder.nickname')" />
    </a-form-item>
    <a-form-item
      field="gender"
      :label="translate('userSetting.basicInfo.form.label.gender')"
      :rules="[
        {
          required: true,
          message: translate('userSetting.form.error.gender.required'),
        },
      ]"
    >
      <a-select v-model="formData.gender" :placeholder="translate('userSetting.basicInfo.placeholder.gender')">
        <a-option value="男">男</a-option>
        <a-option value="女">女</a-option>
        <a-option value="未知">未知</a-option>
      </a-select>
    </a-form-item>
    <a-form-item field="address" :label="translate('userSetting.basicInfo.form.label.address')">
      <a-input v-model="formData.address" :placeholder="translate('userSetting.basicInfo.placeholder.address')" />
    </a-form-item>
    <a-form-item>
      <a-space>
        <a-button type="primary" @click="validate">
          {{ translate('userSetting.save') }}
        </a-button>
        <a-button type="secondary" @click="reset">
          {{ translate('userSetting.reset') }}
        </a-button>
      </a-space>
    </a-form-item>
  </a-form>
</template>

<script lang="ts" setup>
  import { FormInstance } from '@arco-design/web-vue/es/form';
  import { BasicInfoModel } from '@/api/user-center';
  import { Message } from '@arco-design/web-vue';
  import { updateUserBasicInfo } from '@/api/user';
  import { UserInfo } from '@/store/modules/user/types';
  import { PropType } from 'vue';
  import { translate } from '@/locale';

  const props = defineProps({
    data: {
      type: Object as PropType<UserInfo>,
      default() {
        return {};
      },
    },
  });

  const formRef = ref<FormInstance>();
  const formData = ref<BasicInfoModel>({
    id: props.data.id as string,
    name: props.data.name as string,
    nickname: props.data.nickname as string,
    email: props.data.email as string,
    gender: props.data.gender as string,
    address: props.data.address as string,
  });
  const validate = async () => {
    const res = await formRef.value?.validate();
    if (res === undefined) {
      const result = await updateUserBasicInfo(formData.value);
      if (result) {
        Message.success('用户信息保存成功');
      } else {
        Message.error({
          content: '用户信息保存失败',
          duration: 2 * 1000,
        });
      }
    }
  };
  const reset = async () => {
    await formRef.value?.resetFields();
    formData.value = {
      id: props.data.id as string,
      name: '',
      nickname: '',
      email: '',
      gender: '',
      address: '',
    };
  };
</script>

<style scoped lang="less">
  .form {
    width: 540px;
    margin: 0 auto;
  }
</style>
