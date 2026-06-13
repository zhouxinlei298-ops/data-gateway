export default {
  path: 'system',
  name: 'System',
  meta: {
    locale: 'menu.system_management',
    requiresAuth: true,
    icon: 'icon-setting',
    iconType: 'iconfont',
  },
  children: [
    {
      path: 'dict-management',
      name: 'DictManagement',
      component: () => import('@/views/system-management/dict-management/index.vue'),
      meta: {
        locale: 'menu.system_management.dict_manage',
        requiresAuth: true,
        roles: ['*'],
      },
    },
    {
      path: 'cache-management',
      name: 'CacheManagement',
      component: () => import('@/views/system-management/cache-management/index.vue'),
      meta: {
        locale: 'menu.system_management.cache_manage',
        requiresAuth: true,
        roles: ['*'],
      },
    },
  ],
};
