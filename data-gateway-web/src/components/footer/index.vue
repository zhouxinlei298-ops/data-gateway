<template>
  <a-layout-footer class="layout-footer">
    <span class="domainName"> 关于 {{ loginTitle }}</span>
    <a-divider style="border-left: 1px solid #ccc !important" direction="vertical" />
    <span class="domainName"> 隐私政策 </span>
    <a-divider style="border-left: 1px solid #ccc !important" direction="vertical" />
    <span class="domainName"> Copyright <icon-copyright /> sparkzxl {{ fullYear }} </span>
  </a-layout-footer>
</template>

<script lang="ts" setup>
  const fullYear = new Date().getFullYear();
  const loginTitle = import.meta.env.VITE_APP_TITLE;
</script>

<style lang="less" scoped>
  .layout-footer {
    background-color: var(--color-bg-2);
    text-align: center;
    height: 70px;
    min-height: 65px;
    line-height: 65px;
    border-top: 1px dashed var(--color-neutral-6);
  }
  .domainName {
    font-family: 'PingFang SC', serif;
    font-weight: 400;
    font-size: 14px;
    color: var(--color-text-1);
    opacity: 0.8;
  }
</style>
