<template>
  <a-layout class="login">
    <a-layout-header class="layout-header">
      <div class="login-page__head">
        <div class="logo-img">
          <SvgIcon name="logo" :width="60" :height="60" />
        </div>
        <div class="text">{{ loginTitle }}</div>
        <div class="dialog">
          <span>{{ abbreviation }}</span>
        </div>
        <div style="line-height: 23px; width: 300px; text-align: left; margin-left: 50px">
          <span class="tenant-title"> 当前租户 </span>
          <a-link :hoverable="false" style="margin-left: 5px">
            <a-tag size="large" color="arcoblue">
              <template #icon>
                <CIcon type="iconfont" icon="icon-multi-tenant" style="margin-right: 4px" />
              </template>
              {{ tenantName }}
            </a-tag>
          </a-link>
        </div>
      </div>
    </a-layout-header>
    <a-layout-content class="layout-content">
      <LoginForm />
    </a-layout-content>
    <Footer />
  </a-layout>
</template>

<script lang="ts" setup>
  import { useAppStore } from '@/store';
  import defaultSettings from '@/config/setting.config';
  import { tenantManager } from '@sparkzxl/ui-components';
  import Footer from '@/components/footer/index.vue';
  import { useDark } from '@vueuse/core';
  import LoginForm from './module/LoginForm.vue';

  const appStore = useAppStore();

  const loginTitle = import.meta.env.VITE_APP_TITLE;
  const { abbreviation } = defaultSettings;
  const tenantName = ref('');
  const loadTenant = async () => {
    tenantManager.setTenantId('master');
    tenantManager.setTenantName('管理员租户');
    tenantName.value = '管理员租户';
  };
  loadTenant();
  useDark({
    selector: 'body',
    attribute: 'arco-theme',
    valueDark: 'dark',
    valueLight: 'light',
    storageKey: 'arco-theme',
    onChanged(dark: boolean) {
      appStore.toggleTheme(dark);
    },
  });
</script>

<style lang="less" scoped>
  .login {
    width: 100%;
    height: 100%;
    position: absolute;
    top: 0;
    bottom: 0;
  }

  body {
    background-color: var(--color-bg-2);
    display: flex;
    flex-direction: column;
    justify-content: center;
    align-items: center;
    height: 100%;
  }

  span {
    font-size: 12px;
  }

  .layout-header {
    background-color: var(--color-bg-2);
    text-align: center;
    height: 70px;
  }

  .layout-content {
    background: url('@/assets/images/background.jpeg');
    background-size: 100% 100%;
    text-align: center;
    height: calc(100vh - 140px);
  }

  .login-page__head {
    height: 70px;
    background-color: var(--color-bg-3);
    display: flex;
    -webkit-box-align: center;
    -ms-flex-align: center;
    align-items: center;
  }

  .login-page__head .logo-img {
    margin-left: 120px;
  }

  .login-page__head .text {
    font-family: 'Comic Sans MS', sans-serif;
    font-size: 20px;
    font-weight: 400;
    color: var(--color-text-1);
    line-height: 18px;
    letter-spacing: 1px;
  }

  .dialog {
    display: flex;
    -webkit-box-align: center;
    -ms-flex-align: center;
    align-items: center;
    position: relative;
    padding: 0 5px;
    line-height: 22px;
    background: linear-gradient(150deg, #00b0fe, #74c4cf);
    border-radius: 2px;
    margin-left: 8px;
  }

  .dialog:before {
    content: '';
    position: absolute;
    border: 5px solid;
    border-color: transparent #00b0fe transparent transparent;
    left: -10px;
    top: 6px;
  }

  .tenant-title {
    display: inline-block;
    font-weight: 600;
    text-align: center;
    font-family: 'PingFang SC', serif;
    font-size: 16px;
    color: var(--color-text-1);
    vertical-align: middle;
  }
</style>
