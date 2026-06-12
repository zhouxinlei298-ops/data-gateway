<template>
  <a-layout class="layout">
    <a-layout>
      <a-layout>
        <a-layout-sider
          v-if="renderMenu"
          class="layout-sider"
          :breakpoint="'xl'"
          :collapsed="collapse"
          :collapsible="true"
          :width="menuWidth"
          :style="{ paddingTop: navbar ? '60px' : '' }"
          :hide-trigger="true"
          @collapse="setCollapsed"
        >
          <div class="menu-wrapper">
            <div class="left-side">
              <a-space>
                <SvgIcon name="logo" :width="logo.width" :height="logo.height" />
                <a-typography-title>{{ defaultSettings.title }}</a-typography-title>
              </a-space>
            </div>
            <Menu @change:route="refreshBreadcrumb" />
          </div>
        </a-layout-sider>

        <a-layout class="layout-content" :style="paddingStyle">
          <div v-if="navbar" class="layout-navbar">
            <NavBar />
          </div>
          <a-layout-content class="layout-container">
            <Breadcrumb style="height: 20px; margin: 16px 0" :items="breadcrumbList" />
            <component :is="currentBaseLayout" />
          </a-layout-content>
          <Footer v-if="footer" />
        </a-layout>
      </a-layout>
    </a-layout>
  </a-layout>
</template>

<script lang="ts" setup>
  import { ref, computed, watch } from 'vue';
  import Footer from '@/components/footer/index.vue';
  import Menu from '@/components/menu/index.vue';
  import NavBar from '@/components/navbar/index.vue';
  import usePermission from '@/hooks/permission';
  import { useAppStore, useUserStore } from '@/store';
  import { RouteLocationMatched, RouteLocationNormalized, RouteLocationNormalizedLoaded, useRoute, useRouter } from 'vue-router';
  import defaultSettings from '@/config/setting.config';
  import PageLayout from '@/layout/page-layout.vue';
  import BaseLayout from '@/layout/base-layout.vue';

  type LayoutKey = 'pageLayout' | 'baseLayout';

  defineComponent({
    NavBar,
    Menu,
    Footer,
  });
  const route = useRoute();
  // 映射布局名称到组件
  const layoutMap: Record<LayoutKey, Component> = {
    pageLayout: PageLayout,
    baseLayout: BaseLayout,
  };

  // 根据路由 meta 动态选择布局组件
  const currentBaseLayout = computed(() => {
    const layoutType = (route.meta.layout || 'pageLayout') as LayoutKey;
    return layoutMap[layoutType] || layoutMap.pageLayout;
  });

  const appStore = useAppStore();
  const userStore = useUserStore();
  const router = useRouter();
  const breadcrumbList = ref<any[]>([]);
  const filterBreadcrumbList = (routeData: RouteLocationNormalizedLoaded) => {
    breadcrumbList.value = [];
    const matchList: Array<RouteLocationMatched> = routeData.matched;
    if (matchList) {
      matchList.forEach((item: RouteLocationMatched) => {
        const name = item.meta?.locale;
        if (name !== undefined) {
          breadcrumbList.value.push(name);
        }
      });
    }
  };
  filterBreadcrumbList(route);
  const refreshBreadcrumb = (currentRoute: RouteLocationNormalized) => {
    breadcrumbList.value = [];
    const matchList: Array<RouteLocationMatched> = currentRoute.matched;
    if (matchList) {
      matchList.forEach((item: RouteLocationMatched) => {
        const name = item.meta?.locale;
        if (name !== undefined) {
          breadcrumbList.value.push(name);
        }
      });
    }
  };
  const permission = usePermission();
  const navbarHeight = 60;
  const navbar = computed(() => appStore.navbar);
  const renderMenu = computed(() => appStore.menu);
  const footer = computed(() => appStore.footer);
  const logo = ref({
    width: 0,
    height: 0,
  });
  const logoCollapse = (menuCollapse: boolean) => {
    if (menuCollapse) {
      logo.value = {
        width: 30,
        height: 30,
      };
    } else {
      logo.value = {
        width: 60,
        height: 60,
      };
    }
  };
  const menuWidth = computed(() => {
    return appStore.menuCollapse ? 48 : appStore.menuWidth;
  });
  // 使用 watch 监听 menuCollapse 变化来更新 logo
  watch(
    () => appStore.menuCollapse,
    (menuCollapse) => {
      logoCollapse(menuCollapse);
    },
    { immediate: true },
  );
  const collapse = computed(() => {
    return appStore.menuCollapse;
  });
  const paddingStyle = computed(() => {
    const paddingLeft = renderMenu.value ? { paddingLeft: `${menuWidth.value}px` } : {};
    const paddingTop = navbar.value ? { paddingTop: `${navbarHeight}px` } : {};
    return { ...paddingLeft, ...paddingTop };
  });
  const setCollapsed = (val: boolean) => {
    appStore.updateSettings({ menuCollapse: val });
  };
  watch(
    () => userStore.roles,
    (roleValue) => {
      if (roleValue && !permission.accessRouter(route)) router.push({ name: 'notFound' });
    },
  );
</script>

<style scoped lang="less">
  @nav-size-height: 60px;
  @layout-max-width: 1100px;

  .layout {
    width: 100%;
    height: 100%;

    .layout-sider {
      background: var(--color-menu-dark-bg);
      position: fixed;
      top: 0;
      left: 0;
      z-index: 99;
      height: 100%;
      padding-top: 0 !important;

      .left-side {
        display: flex;
        align-items: center;
        padding-left: 8px;
        background: var(--color-menu-dark-bg);
        height: 60px;

        .arco-typography {
          font-family: 'Comic Sans MS', sans-serif;
          color: #fff;
          font-size: 20px;
          max-width: 173px;
          padding-bottom: 10px;
        }
      }

      &::after {
        position: absolute;
        top: 0;
        right: -1px;
        display: block;
        width: 1px;
        height: 100%;
        background-color: var(--color-border);
        content: '';
      }

      > :deep(.arco-layout-sider-children) {
        overflow-y: hidden;
        top: 0;
      }

      .menu-wrapper {
        height: 100%;
        overflow: auto;
        overflow-x: hidden;

        :deep(.arco-menu) {
          height: calc(100% - 60px) !important;

          ::-webkit-scrollbar {
            width: 12px;
            height: 4px;
          }

          ::-webkit-scrollbar-thumb {
            border: 4px solid transparent;
            background-clip: padding-box;
            border-radius: 7px;
            background-color: var(--color-text-4);
          }

          ::-webkit-scrollbar-thumb:hover {
            background-color: var(--color-text-3);
          }
        }
      }
    }

    .layout-content {
      min-width: @layout-max-width;
      min-height: 100vh;
      overflow-y: hidden;
      background-color: var(--color-fill-2);
      transition: all 0.2s cubic-bezier(0.34, 0.69, 0.1, 1);

      .layout-navbar {
        transition: all 0.2s cubic-bezier(0.34, 0.69, 0.1, 1);
        position: fixed;
        top: 0;
        left: 250px;
        z-index: 100;
        width: 100%;
        min-width: @layout-max-width;
        height: @nav-size-height;
      }
      .layout-container {
        padding: 0 20px 20px 20px;
      }
    }

    .arco-layout-sider-collapsed {
      .left-side {
        width: 50px;

        .arco-typography {
          color: transparent;
        }
      }

      + .layout-content {
        .layout-navbar {
          left: 50px !important;

          .navbar {
            width: calc(100% - 50px) !important;
          }
        }
      }
    }
  }
</style>
