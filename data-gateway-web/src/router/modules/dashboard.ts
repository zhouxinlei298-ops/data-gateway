import { HOME_ROUTE_NAME } from '@/router/constants';

export default {
  path: '/',
  name: HOME_ROUTE_NAME,
  component: () => import('@/views/dashboard/workplace/index.vue'),
  meta: {
    locale: 'menu.home',
    requiresAuth: true,
    layout: 'baseLayout',
    icon: 'icon-home',
    iconType: 'iconfont',
    roles: ['*'],
  },
};
