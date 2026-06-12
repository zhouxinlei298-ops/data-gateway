import { createRouter, createWebHistory, LocationQueryRaw } from 'vue-router';
// eslint-disable-next-line import/no-named-as-default
import NProgress from 'nprogress';
import 'nprogress/nprogress.css';

import usePermission from '@/hooks/permission';
import { useUserStore } from '@/store';
import { tokenManager } from '@sparkzxl/ui-components';
import defaultSettings from '@/config/setting.config';
import { FORBIDDEN_ERROR_ROUTE, INTERNAL_SERVER_ERROR_ROUTE, NOT_FOUND_ROUTE, REDIRECT_MAIN } from '@/router/base';
import { DEFAULT_ROUTE_NAME, LOGIN_ROUTE_REDIRECT, LOGIN_ROUTE_NAME, NOT_FOUND } from '@/router/constants';
import { LOGIN_ROUTE_DATA } from './modules/login';
import appRoutes from './modules';

export const DEFAULT_LAYOUT = () => import('@/layout/default-layout.vue');

const { routesWhiteList } = defaultSettings;
NProgress.configure({ showSpinner: false }); // NProgress Configuration

const router = createRouter({
  history: createWebHistory(''),
  routes: [
    LOGIN_ROUTE_DATA,
    {
      name: DEFAULT_ROUTE_NAME,
      path: '/',
      component: DEFAULT_LAYOUT,
      children: appRoutes,
    },
    REDIRECT_MAIN,
    NOT_FOUND_ROUTE,
    INTERNAL_SERVER_ERROR_ROUTE,
    FORBIDDEN_ERROR_ROUTE,
  ],
  scrollBehavior() {
    return { top: 0 };
  },
});

router.beforeEach(async (to, from, next) => {
  NProgress.start();
  const userStore = useUserStore();
  function crossroads() {
    const Permission = usePermission();
    if (Permission.accessRouter(to)) {
      next();
    } else {
      const destination = Permission.findFirstPermissionRoute(appRoutes, userStore.roles) || NOT_FOUND;
      next(destination);
    }
    NProgress.done();
  }
  if (tokenManager.getAccessToken()) {
    if (to.name === LOGIN_ROUTE_NAME) {
      next({ path: '/' });
      NProgress.done();
    }
    if (userStore.roles.length > 0) {
      crossroads();
    } else {
      try {
        await userStore.info();
        crossroads();
        // eslint-disable-next-line @typescript-eslint/no-unused-vars
      } catch (error) {
        await userStore.logout();
        next(
          LOGIN_ROUTE_REDIRECT({
            query: {
              redirect: to.name,
              ...to.query,
            } as LocationQueryRaw,
          }),
        );
        NProgress.done();
      }
    }
  } else {
    if (routesWhiteList.indexOf(<string>to.name) !== -1) {
      next();
      NProgress.done();
      return;
    }
    next(
      LOGIN_ROUTE_REDIRECT({
        query: {
          redirect: to.name,
          ...to.query,
        } as LocationQueryRaw,
      }),
    );
    NProgress.done();
  }
});

export default router;
