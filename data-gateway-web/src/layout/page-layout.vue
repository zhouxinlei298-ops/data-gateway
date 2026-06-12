<template>
  <router-view v-slot="{ Component, route }">
    <a-card
      :bordered="false"
      class="layout-card-auto"
      :header-style="{ height: '65px', border: 0 }"
      :body-style="{ padding: '0 20px 20px 20px' }"
      :title="t((route?.meta?.locale as string) || '')"
    >
      <transition mode="out-in" name="fade-transform" appear>
        <component :is="Component" :key="route.fullPath" />
      </transition>
    </a-card>
  </router-view>
</template>

<script lang="ts" setup>
  import { useI18n } from 'vue-i18n';

  const { t } = useI18n();
</script>

<style scoped lang="less">
  .layout-card-auto {
    border-radius: 4px;
    height: calc(100vh - 20vh);
    overflow-y: auto;
  }
</style>
