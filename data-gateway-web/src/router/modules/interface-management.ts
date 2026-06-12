export default {
  path: 'interface',
  name: 'UserCenter',
  component: () => import('@/views/interface-management/index.vue'),
  meta: {
    locale: 'menu.api_management',
    requiresAuth: true,
    icon: 'icon-api-management',
    iconType: 'iconfont',
  },
  children: [
    {
      path: 'api-model',
      name: 'ApiModelManagement',
      component: () => import('@/views/interface-management/api-model-list/index.vue'),
      meta: {
        locale: 'menu.api_management.api_model_manage',
        requiresAuth: true,
        roles: ['*'],
      },
    },
    {
      path: 'api-list',
      name: 'ApiManagement',
      component: () => import('@/views/interface-management/api-list/index.vue'),
      meta: {
        locale: 'menu.api_management.api_manage',
        requiresAuth: true,
        roles: ['*'],
      },
    },
  ],
};
