<template>
  <a-drawer width="620px" unmount-on-close :visible="visible" cancel-text="关闭" ok-text="确定" @ok="cancel" @cancel="cancel">
    <template #title>{{ translate('tenant.title') }}</template>
    <a-alert>双击切换租户</a-alert>
    <a-row :gutter="24">
      <a-col v-if="operation" :span="12" class="wrapper">
        <div class="card-wrap">
          <a-card :bordered="false" hoverable @click="addData">
            <a-result title="新建租户" style="height: 162px; border-radius: 4px">
              <template #icon>
                <icon-plus style="font-size: 25px" />
              </template>
            </a-result>
          </a-card>
        </div>
      </a-col>
      <a-col v-for="item in tableData" :key="item.tenantId" :span="12" class="wrapper">
        <div class="card-wrap">
          <a-tooltip content="双击切换租户">
            <a-card :class="tenantId === item.tenantId ? 'checked' : ''" :bordered="false" hoverable @dblclick="changeTenant(item)">
              <a-card-meta style="height: 162px">
                <template #title>
                  <CIcon type="iconfont" icon="icon-multi-tenant" :size="15" style="margin-right: 4px" />
                  <a-typography-text style="padding-right: 10px">
                    {{ item.name }}
                  </a-typography-text>
                  <a-tag v-if="item.status == true" size="small" color="green">
                    <template #icon>
                      <icon-check-circle-fill />
                    </template>
                    <span>{{ item.statusName }}</span>
                  </a-tag>
                  <a-tag v-else size="small" color="red">
                    <template #icon>
                      <icon-check-circle-fill />
                    </template>
                    <span>{{ item.statusName }}</span>
                  </a-tag>
                </template>
                <template #description>
                  <p>
                    <span style="font-size: 14px; color: rgb(var(--gray-6))">租户id：</span>
                    <span>{{ item.tenantId }}</span>
                  </p>
                  <p>
                    <span style="font-size: 14px; color: rgb(var(--gray-6))">API数量：</span>
                    <span>{{ item.apiCount }}</span>
                  </p>
                </template>
              </a-card-meta>
              <template #actions>
                <div v-if="operation && hasAuth && item.tenantId !== 'master'">
                  <a-space justify="center">
                    <a-button
                      v-debounce:click="300"
                      size="small"
                      type="primary"
                      :disabled="tenantId === item.tenantId"
                      @click="editData(item)"
                    >
                      <template #icon>
                        <icon-edit />
                      </template>
                      编辑
                    </a-button>
                    <a-button
                      v-debounce:click="300"
                      size="small"
                      status="danger"
                      :disabled="tenantId === item.tenantId"
                      @click="deleteData(item)"
                    >
                      <template #icon>
                        <icon-delete />
                      </template>
                      删除
                    </a-button>
                  </a-space>
                </div>
                <div v-if="item.tenantId === 'master'">
                  <a-button type="dashed"><icon-stop style="color: red" />禁止删除MASTER</a-button>
                </div>
              </template>
            </a-card>
          </a-tooltip>
        </div>
      </a-col>
    </a-row>
  </a-drawer>
  <EditModal
    v-model:visible="editFormVisible"
    :title="editFormTitle"
    :data="editParam"
    :config="editFormConfig"
    custom-data-type="user"
    @event="handleEvent"
  />

  <!-- 删除确认 Modal -->
  <DeleteConfirmModal
    v-model:visible="deleteModalVisible"
    :tenant-id="currentDeleteRow?.tenantId"
    :row-id="currentDeleteRow?.id"
    @success="fetchData"
  />
</template>

<script lang="ts" setup>
  import { onMounted } from 'vue';
  import { useAppStore } from '@/store';
  import { list } from '@/api/tenant';
  import { tenantManager } from '@sparkzxl/ui-components';
  import { TenantInfo } from '@/types/tenantInfo';

  import useEventHandle from '@/hooks/eventHandler';
  import { translate } from '@/locale';
  import { resolveDependencies } from './module/data-handlers';
  import dataConfig from './module/data-config.json';
  import DeleteConfirmModal from './DeleteConfirmModal.vue';

  const emit = defineEmits(['cancel', 'refresh']);

  const props = defineProps({
    // 需要双向绑定的 props 变量值，也就是父组件通过 v-model 与子组件双向绑定的变量
    operation: {
      type: Boolean,
      required: true,
      default: () => false,
    },
  });

  const hasAuth = ref(false);
  const loadAuth = () => {
    if (props.operation) {
      hasAuth.value = true;
    }
  };
  loadAuth();
  const appStore = useAppStore();
  const visible = computed(() => appStore.tenantSettings);
  const cancel = () => {
    appStore.updateSettings({ tenantSettings: false });
    emit('cancel');
  };

  const tableData = ref<any[]>([]);
  const tenantId = tenantManager.getTenantId();
  const fetchData = async () => {
    tableData.value = await list();
  };
  fetchData();

  const changeTenant = async (data: TenantInfo) => {
    tenantManager.setTenantId(data.tenantId);
    tenantManager.setTenantName(data.name);
    appStore.updateSettings({ tenantSettings: false });
    emit('refresh');
  };

  const editFormTitle = ref('新建租户');
  const editFormVisible = ref(false);
  const editParam = ref({});
  const editFormConfig = ref();
  onMounted(() => {
    editFormConfig.value = resolveDependencies(dataConfig as any);
  });
  const addData = () => {
    editFormTitle.value = '新建租户';
    editFormVisible.value = true;
  };
  const editData = (row: any) => {
    editFormTitle.value = '修改租户';
    editParam.value = { ...row };
    editFormVisible.value = true;
  };

  // 删除确认 Modal 相关
  const deleteModalVisible = ref(false);
  const currentDeleteRow = ref<any>(null);

  const deleteData = (row: any) => {
    currentDeleteRow.value = row;
    deleteModalVisible.value = true;
  };

  const search = () => {
    fetchData();
  };
  const closeModal = (data: any) => {
    editFormVisible.value = data;
    editParam.value = {};
  };
  const handleEvent = useEventHandle({
    add: addData,
    delete: deleteData,
    edit: editData,
    search,
    close: closeModal,
  });
</script>

<style scoped lang="less">
  .fixed-settings {
    position: fixed;
    top: 280px;
    right: 0;

    svg {
      font-size: 18px;
      vertical-align: -4px;
    }
  }

  .card-wrap {
    height: 180px;
    transition: all 0.3s;
    border-radius: 4px;
    margin-top: 10px;

    .arco-card {
      width: 100%;
      border: 1px solid var(--color-neutral-3);
    }
    .checked {
      border: 1px solid rgb(var(--arcoblue-5));
      background-color: var(--color-neutral-1);
    }

    &:hover {
      transform: translateY(-4px);
      cursor: pointer;
    }

    :deep(.arco-card) {
      height: 100%;
      border-radius: 4px;

      .arco-card-body {
        height: 100%;

        .arco-space {
          width: 100%;
          height: 100%;

          .arco-space-item {
            height: 100%;

            &:last-child {
              flex: 1;
            }

            .arco-card-meta {
              height: 100%;
              display: flex;
              flex-flow: column;

              .arco-card-meta-content {
                flex: 1;

                .arco-card-meta-description {
                  margin-top: 8px;
                  color: rgb(var(--gray-6));
                  line-height: 20px;
                  font-size: 12px;
                }
              }

              .arco-card-meta-footer {
                margin-top: 0;
              }
            }
          }
        }
      }
    }

    :deep(.arco-card-meta-title) {
      display: flex;
      align-items: center;

      // To prevent the shaking
      line-height: 28px;
    }

    :deep(.arco-card-meta-footer) {
      display: flex;
      align-items: center;
      justify-content: center;
    }

    :deep(.arco-skeleton-line) {
      &:last-child {
        display: flex;
        justify-content: flex-end;
        margin-top: 20px;
      }
    }
  }
</style>
