<template>
  <div class="navbar">
    <div class="left-side">
      <a-tooltip :content="translate('settings.changeTenant')" position="rt">
        <a-link :hoverable="false" @click="setTenantVisible">
          <a-tag size="large" color="arcoblue">
            <template #icon>
              <CIcon type="iconfont" icon="icon-multi-tenant" style="margin-right: 4px" />
            </template>
            {{ tenantName }}
          </a-tag>
        </a-link>
      </a-tooltip>
    </div>
    <ul class="right-side">
      <li>
        <a-tooltip :content="translate('settings.language')">
          <a-button v-debounce:click="200" class="nav-btn" type="outline" :shape="'circle'" @click="setDropDownVisible">
            <template #icon>
              <icon-language />
            </template>
          </a-button>
        </a-tooltip>
        <a-dropdown trigger="click" @select="changeLocale as any">
          <div ref="triggerBtn" class="trigger-btn"></div>
          <template #content>
            <a-doption v-for="item in locales" :key="item.value" :value="item.value">
              <template #icon>
                <icon-check v-show="item.value === currentLocale" />
              </template>
              {{ item.label }}
            </a-doption>
          </template>
        </a-dropdown>
      </li>
      <li>
        <a-tooltip :content="theme === 'light' ? translate('settings.navbar.theme.toDark') : translate('settings.navbar.theme.toLight')">
          <a-button v-debounce:click="200" class="nav-btn" type="outline" :shape="'circle'" @click="handleToggleTheme">
            <template #icon>
              <icon-moon-fill v-if="theme === 'dark'" />
              <icon-sun-fill v-else />
            </template>
          </a-button>
        </a-tooltip>
      </li>
      <li>
        <a-tooltip :content="translate('settings.navbar.alerts')">
          <div class="message-box-trigger">
            <a-badge :count="9" dot>
              <a-button v-debounce:click="200" class="nav-btn" type="outline" :shape="'circle'" @click="setPopoverVisible">
                <icon-notification />
              </a-button>
            </a-badge>
          </div>
        </a-tooltip>
        <a-popover
          trigger="click"
          :arrow-style="{ display: 'none' }"
          :content-style="{ padding: 0, minWidth: '400px' }"
          content-class="message-popover"
        >
          <div ref="refBtn" class="ref-btn"></div>
          <template #content>
            <message-box />
          </template>
        </a-popover>
      </li>
      <li>
        <a-tooltip :content="isFullscreen ? translate('settings.navbar.screen.toExit') : translate('settings.navbar.screen.toFull')">
          <a-button v-debounce:click="200" class="nav-btn" type="outline" :shape="'circle'" @click="toggleFullScreen">
            <template #icon>
              <icon-fullscreen-exit v-if="isFullscreen" />
              <icon-fullscreen v-else />
            </template>
          </a-button>
        </a-tooltip>
      </li>
      <li>
        <a-tooltip :content="translate('settings.title')">
          <a-button v-debounce:click="200" class="nav-btn" type="outline" :shape="'circle'" @click="setVisible">
            <template #icon>
              <icon-settings />
            </template>
          </a-button>
        </a-tooltip>
      </li>
      <li>
        <a-dropdown trigger="hover">
          <a-avatar :size="32" :style="{ marginRight: '8px', cursor: 'pointer' }">
            <img alt="avatar" src="https://i.gtimg.cn/club/item/face/img/2/15922_100.gif" />
          </a-avatar>
          <template #content>
            <a-doption>
              <a-space @click="$router.push({ name: 'info' })">
                <icon-user />
                <span>
                  {{ translate('messageBox.userCenter') }}
                </span>
              </a-space>
            </a-doption>
            <a-doption>
              <a-space @click="$router.push({ name: 'setting' })">
                <icon-settings />
                <span>
                  {{ translate('messageBox.userSettings') }}
                </span>
              </a-space>
            </a-doption>
            <a-doption>
              <a-space v-debounce:click="200" @click="handleLogout">
                <icon-export />
                <span>
                  {{ translate('messageBox.logout') }}
                </span>
              </a-space>
            </a-doption>
          </template>
        </a-dropdown>
      </li>
    </ul>
  </div>
  <tenant-setting :operation="true" @refresh="loadTenantName(true)" />
</template>

<script lang="ts" setup>
  import useLocale from '@/hooks/locale';
  import useUser from '@/hooks/user';
  import { LOCALE_OPTIONS, translate } from '@/locale';
  import { useAppStore } from '@/store';
  import TenantSetting from '@/components/tenant-setting/index.vue';
  import { useFullscreen } from '@vueuse/core';
  import { tenantManager } from '@sparkzxl/ui-components';
  import { useRouter } from 'vue-router';
  import { HOME_ROUTE_NAME } from '@/router/constants';
  import MessageBox from '../message-box/index.vue';

  const appStore = useAppStore();
  const { logout } = useUser();
  const { changeLocale, currentLocale }: any = useLocale();
  const { isFullscreen, toggle: toggleFullScreen } = useFullscreen();
  const locales = [...LOCALE_OPTIONS];

  const tenantName = ref('');
  const router = useRouter();
  const isRefreshing = ref(false);

  const loadTenantName = async (load: boolean) => {
    if (load && !isRefreshing.value) {
      // 防止多次触发刷新
      isRefreshing.value = true;
      try {
        // 先关闭 tenant settings drawer
        appStore.updateSettings({ tenantSettings: false });
        // 使用 router 导航而不是 window.location.href 来避免请求被取消
        await router.push({ name: HOME_ROUTE_NAME });
        // 刷新页面以重新初始化所有数据
        window.location.reload();
      } finally {
        isRefreshing.value = false;
      }
    }
    tenantName.value = tenantManager.getTenantName() as string;
  };
  loadTenantName(false);

  // 创建一个本地响应式变量来跟踪暗黑模式状态
  const isDark = ref(appStore.theme === 'dark');

  // 计算属性，供模板使用
  const theme = computed(() => (isDark.value ? 'dark' : 'light'));

  // 同步 appStore.theme 到 isDark（单向同步，避免循环）
  watch(
    () => appStore.theme,
    (newTheme) => {
      const shouldBeDark = newTheme === 'dark';
      // 只在值真正不同时更新
      if (isDark.value !== shouldBeDark) {
        isDark.value = shouldBeDark;
        // 同步更新 DOM
        if (shouldBeDark) {
          document.body.setAttribute('arco-theme', 'dark');
        } else {
          document.body.removeAttribute('arco-theme');
        }
      }
    },
    { immediate: true },
  );

  const handleToggleTheme = () => {
    const newTheme = isDark.value ? 'light' : 'dark';
    // 直接更新 store，让 watch 来处理 DOM 更新
    appStore.updateSettings({ theme: newTheme });
  };
  const setVisible = () => {
    appStore.updateSettings({ globalSettings: true });
  };
  const setTenantVisible = () => {
    appStore.updateSettings({ tenantSettings: true });
  };
  const refBtn = ref();
  const triggerBtn = ref();
  const setPopoverVisible = () => {
    const event = new MouseEvent('click', {
      view: window,
      bubbles: true,
      cancelable: true,
    });
    refBtn.value.dispatchEvent(event);
  };
  const handleLogout = () => {
    logout();
  };
  const setDropDownVisible = () => {
    const event = new MouseEvent('click', {
      view: window,
      bubbles: true,
      cancelable: true,
    });
    triggerBtn.value.dispatchEvent(event);
  };
</script>

<style scoped lang="less">
  .navbar {
    display: flex;
    justify-content: space-between;
    height: 100%;
    background-color: var(--color-bg-2);
    border-bottom: 1px solid var(--color-border);
    width: calc(100% - 250px);
  }

  .left-side {
    display: flex;
    align-items: center;
    padding-left: 20px;
  }

  .right-side {
    display: flex;
    padding-right: 20px;
    list-style: none;

    :deep(.locale-select) {
      border-radius: 20px;
    }

    li {
      display: flex;
      align-items: center;
      padding: 0 10px;
    }
    a-link {
      text-decoration: none;
    }
    a {
      color: var(--color-text-1);
      text-decoration: none;
    }

    .nav-btn {
      border-color: rgb(var(--gray-2));
      color: rgb(var(--gray-8));
      font-size: 16px;
    }

    .trigger-btn,
    .ref-btn {
      position: absolute;
      bottom: 14px;
    }

    .trigger-btn {
      margin-left: 14px;
    }
  }
</style>

<style lang="less">
  .message-popover {
    .arco-popover-content {
      margin-top: 0;
    }
  }

  .arco-dropdown-list-wrapper {
    max-height: 100vh !important;
  }
</style>
