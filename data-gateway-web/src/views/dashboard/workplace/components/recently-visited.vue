<template>
  <a-card
    :title="translate('workplace.recently.visited')"
    :bordered="false"
    :header-style="{ paddingBottom: '0' }"
    :body-style="{ paddingTop: '26px' }"
  >
    <div style="margin-bottom: -1rem">
      <a-row :gutter="8">
        <a-col v-for="link in links" :key="link.text" :span="8" class="wrapper">
          <div class="icon">
            <CIcon type="iconfont" :icon="link.icon" :size="20" />
          </div>
          <a-typography-paragraph class="text">
            {{ translate(link.text) }}
          </a-typography-paragraph>
        </a-col>
      </a-row>
    </div>
  </a-card>
</template>

<script setup lang="ts">
  import { translate } from '@/locale';

  const links = [
    {
      text: 'workplace.contentManagement',
      icon: 'icon-storage',
    },
    {
      text: 'workplace.contentStatistical',
      icon: 'icon-file',
    },
    {
      text: 'workplace.advanced',
      icon: 'icon-settings',
    },
  ];
</script>

<style lang="less" scoped></style>
