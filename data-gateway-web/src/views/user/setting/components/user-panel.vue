<template>
  <a-card :bordered="false">
    <a-space :size="54">
      <a-avatar :size="100" class="info-avatar">
        <template #trigger-icon>
          <icon-camera />
        </template>
        <img v-if="avatar" :src="avatar" />
      </a-avatar>
      <a-descriptions
        :data="renderData"
        :column="2"
        align="right"
        layout="inline-horizontal"
        :label-style="{
          width: '140px',
          fontWeight: 'normal',
          color: 'rgb(var(--gray-8))',
        }"
        :value-style="{
          width: '200px',
          paddingLeft: '8px',
          textAlign: 'left',
        }"
      >
        <template #label="{ label }">{{ translate(label) }} :</template>
        <template #value="{ value, data }">
          <a-tag v-if="data.label === 'userSetting.label.userType'" color="blue" size="small">{{ value }}</a-tag>
          <span v-else>{{ value }}</span>
        </template>
      </a-descriptions>
    </a-space>
  </a-card>
</template>

<script lang="ts" setup>
  import type { DescData } from '@arco-design/web-vue/es/descriptions/interface';
  import { PropType } from 'vue';
  import { UserInfo } from '@/store/modules/user/types';
  import { translate } from '@/locale';

  const props = defineProps({
    data: {
      type: Object as PropType<UserInfo>,
      default() {
        return {};
      },
    },
  });
  const avatar = props.data.avatar !== '' ? props.data.avatar : 'https://i.gtimg.cn/club/item/face/img/2/15922_100.gif';
  const renderData = [
    {
      label: 'userSetting.label.username',
      value: props.data.username,
    },
    {
      label: 'userSetting.label.name',
      value: props.data.name,
    },
    {
      label: 'userSetting.label.phone',
      value: props.data.phoneNumber,
    },
    {
      label: 'userSetting.label.userType',
      value: props.data.userTypeName,
    },
    {
      label: 'userSetting.label.createdAt',
      value: props.data.createdAt,
    },
  ] as DescData[];
</script>

<style scoped lang="less">
  .arco-card {
    padding: 14px 0 4px 4px;
    border-radius: 4px;
  }
  :deep(.arco-avatar-trigger-icon-button) {
    width: 32px;
    height: 32px;
    line-height: 32px;
    background-color: #e8f3ff;
    .arco-icon-camera {
      margin-top: 8px;
      color: rgb(var(--arcoblue-6));
      font-size: 14px;
    }
  }
</style>
