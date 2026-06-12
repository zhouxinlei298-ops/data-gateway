<template>
  <a-card
    :title="translate('workplace.quick.operation')"
    :bordered="false"
    :header-style="{ paddingBottom: '0', border: 0 }"
    :body-style="{
      padding: '10px 20px 0 20px',
    }"
  >
    <template #extra>
      <a-link>{{ translate('workplace.quickOperation.setup') }}</a-link>
    </template>
    <a-row :gutter="8" style="padding-top: 25px">
      <a-col v-for="link in links" :key="link" :span="8" class="wrapper" @click="jumpRoute(link.url)">
        <div class="icon">
          <CIcon type="iconfont" :icon="link.icon" :size="20" />
        </div>
        <a-typography-paragraph class="text">
          {{ translate(link.text) }}
        </a-typography-paragraph>
      </a-col>
    </a-row>
    <a-divider class="split-line" style="margin: 0" />
  </a-card>
</template>

<script setup lang="ts">
  import { useRouter } from 'vue-router';
  import { translate } from '@/locale';

  const links: any = [
    {
      text: 'menu.application_management',
      icon: 'icon-application-management',
      url: 'ApplicationManagement',
    },
    {
      text: 'menu.api_management.api_model_manage',
      icon: 'icon-model-manager',
      url: 'ApiModelManagement',
    },
    {
      text: 'menu.api_management',
      icon: 'icon-api-management',
      url: 'ApiManagement',
    },
    {
      text: 'menu.task_management',
      icon: 'icon-task',
      url: 'TaskList',
    },
    {
      text: 'menu.task_management.task_instance_list',
      icon: 'icon-task-instance',
      url: 'TaskInstanceList',
    },
    { text: 'menu.system_management', icon: 'icon-setting', url: 'DictManagement' },
  ];

  const router = useRouter();
  const jumpRoute = (url: string) => {
    router.push({
      name: url,
    });
  };
</script>

<style scoped lang="less"></style>
