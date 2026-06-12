<script lang="tsx">
  import usePermission from '@/hooks/permission';
  import { useAppStore } from '@/store';
  import { compile, computed, defineComponent, h, ref, watch } from 'vue';
  import { useI18n } from 'vue-i18n';
  import { RouteRecordNormalized, RouteRecordRaw, useRoute, useRouter } from 'vue-router';
  import { DEFAULT_ROUTE_NAME } from '@/router/constants';

  export default defineComponent({
    emits: ['collapse', 'change:route'],
    setup(props, { emit }) {
      const { t } = useI18n();
      const appStore = useAppStore();
      const permission = usePermission();
      const router = useRouter();
      const route = useRoute();
      const collapsed = ref(false);
      const appRoute = computed(() => {
        return router.getRoutes().find((el) => el.name === DEFAULT_ROUTE_NAME) as RouteRecordNormalized;
      });
      const menuTree = computed(() => {
        const copyRouter = JSON.parse(JSON.stringify(appRoute.value.children));
        function travel(_routes: RouteRecordRaw[], layer: number) {
          if (!_routes) return null;
          const collector: any = _routes.map((element) => {
            // no access
            if (!permission.accessRouter(element)) {
              return null;
            }

            // leaf node
            if (!element.children) {
              return element;
            }

            // route filter hideInMenu true
            element.children = element.children.filter((x) => x.meta?.hideInMenu !== true);

            // Associated child node
            const subItem = travel(element.children, layer);
            if (subItem.length) {
              element.children = subItem;
              return element;
            }
            // the else logic
            if (layer > 1) {
              element.children = subItem;
              return element;
            }

            if (element.meta?.hideInMenu === false) {
              return element;
            }

            return null;
          });
          return collector.filter(Boolean);
        }
        return travel(copyRouter, 0);
      });

      // In this case only two levels of menus are available
      // You can expand as needed

      const selectedKey = ref<string[]>([]);
      const goto = (item: RouteRecordRaw) => {
        // eslint-disable-next-line vue/custom-event-name-casing
        router.push({
          name: item.name,
        });
      };
      watch(
        route,
        (newVal) => {
          if (newVal.meta.requiresAuth && !newVal.meta.hideInMenu) {
            const key = newVal.matched[2]?.name as string;
            selectedKey.value = [key];
            // eslint-disable-next-line vue/custom-event-name-casing
            emit('change:route', newVal);
          }
        },
        {
          immediate: true,
        },
      );
      watch(
        () => appStore.menuCollapse,
        (newVal) => {
          collapsed.value = newVal;
        },
        {
          immediate: true,
        },
      );
      const setCollapse = (val: boolean) => {
        appStore.updateSettings({ menuCollapse: val });
      };

      const renderSubMenu = () => {
        function travel(_route: RouteRecordRaw[], nodes = []) {
          if (_route) {
            _route.forEach((element) => {
              // This is demo, modify nodes as needed  <CIcon type="iconfont" icon="${element?.meta?.icon}"/>
              const iconType = element?.meta?.iconType;
              const icon = element?.meta?.icon ? `<CIcon type="${iconType}" icon="${element?.meta?.icon}" :size="20"/>` : ``;
              const locale = (element?.meta?.locale || '') as string;
              let r: NonNullable<unknown>;
              if (element?.children === undefined) {
                r = (
                  <a-menu-item
                    key={element?.name}
                    v-slots={{
                      icon: () => h(compile(icon)),
                      title: () => h(compile(t(locale))),
                    }}
                    onClick={() => goto(element)}
                  >
                    {t((element?.meta?.locale as string) || '')}
                  </a-menu-item>
                );
              } else {
                r = (
                  <a-sub-menu
                    key={element?.name}
                    v-slots={{
                      icon: () => h(compile(icon)),
                      title: () => h(compile(t(locale))),
                    }}
                  >
                    {element?.children?.map((elem) => {
                      return (
                        <a-menu-item key={elem.name} onClick={() => goto(elem)}>
                          {t((elem?.meta?.locale as string) || '')}
                          {travel(elem.children ?? [])}
                        </a-menu-item>
                      );
                    })}
                  </a-sub-menu>
                );
              }
              nodes.push(r as never);
            });
          }
          return nodes;
        }
        return travel(menuTree.value);
      };
      return () => (
        <a-menu
          theme="dark"
          v-model:collapsed={collapsed.value}
          show-collapse-button
          auto-open={false}
          selected-keys={selectedKey.value}
          auto-open-selected={true}
          level-indent={34}
          accordion={true}
          onCollapse={setCollapse}
        >
          {renderSubMenu()}
        </a-menu>
      );
    },
  });
</script>

<style lang="less" scoped>
  :deep(.arco-menu-inner) {
    .arco-menu-inline-header {
      display: flex;
      align-items: center;
    }
    .arco-icon {
      &:not(.arco-icon-down) {
        font-size: 18px;
      }
    }
  }
</style>
