<template>
  <div class="container">
    <a-row style="margin-bottom: 16px">
      <a-col :span="24">
        <UserPanel :data="userStore" />
      </a-col>
    </a-row>
    <a-row class="wrapper">
      <a-col :span="24">
        <a-tabs :active-key="activeKey" type="rounded">
          <a-tab-pane key="1" :title="translate('userSetting.tab.basicInformation')">
            <BasicInformation :data="userStore" />
          </a-tab-pane>
          <a-tab-pane key="2" :title="translate('userSetting.tab.securitySettings')">
            <SecuritySettings :data="userStore" />
          </a-tab-pane>
          <a-tab-pane v-if="userStore.userType === 'enterprise'" key="3" :title="translate('userSetting.tab.certification')">
            <Certification :data="userStore" />
          </a-tab-pane>
        </a-tabs>
      </a-col>
    </a-row>
  </div>
</template>

<script lang="ts" setup>
  import { useUserStore } from '@/store';
  import UserPanel from './components/user-panel.vue';
  import BasicInformation from './components/basic-information.vue';
  import SecuritySettings from './components/security-settings.vue';
  import Certification from './components/certification.vue';
  import { translate } from '@/locale';

  defineComponent({ UserPanel, BasicInformation, SecuritySettings, Certification });
  const userStore = useUserStore();
  const activeKey = ref('1');
</script>

<style scoped lang="less">
  .container {
    padding: 0 20px 20px 20px;
  }

  .wrapper {
    padding: 20px 0 0 20px;
    min-height: 580px;
    background-color: var(--color-bg-2);
    border-radius: 4px;
  }

  :deep(.section-title) {
    margin-top: 0;
    margin-bottom: 16px;
    font-size: 14px;
  }
</style>
