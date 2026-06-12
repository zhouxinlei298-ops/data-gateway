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
      path: 'value-mapping-management',
      name: 'ValueMappingManagement',
      component: () => import('@/views/system-management/value-mapping-management/index.vue'),
      meta: {
        locale: 'menu.system_management.value_mapping_manage',
        requiresAuth: true,
        roles: ['*'],
      },
    },
    {
      path: 'mapping-rule-management',
      name: 'MappingRuleManagement',
      component: () => import('@/views/system-management/mapping-rule-management/index.vue'),
      meta: {
        locale: 'menu.system_management.mapping_rule_manage',
        requiresAuth: true,
        roles: ['*'],
      },
    },
    {
      path: 'mapping-rule-template-management',
      name: 'MappingRuleTemplateManagement',
      component: () => import('@/views/system-management/mapping-rule-template-management/index.vue'),
      meta: {
        locale: 'menu.system_management.mapping_rule_template_manage',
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
