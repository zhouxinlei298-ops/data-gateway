<template>
  <div>
    <QueryForm v-model="queryParam" :config="queryFormConfig" @event="handleEvent" />
    <PTable
      :scrollbar="true"
      :scroll="tableScroll"
      :data="tableData"
      :loading="loading"
      pagination
      :total="pageTotal"
      :config="tableConfig"
      :page-param="pageParam"
      @update:page="updatePageParam"
      @event="handleEvent"
    />
    <application-edit :visible="editFormVisible" :data="createApplicationParam" @event="handleEvent" />
    <ApplicationDetail :visible="detailFormVisible" :data="editParam" @event="handleEvent" />
    <ImportModal
      v-model:visible="importVisible"
      title="导入应用配置"
      action="/api/admin/application/import"
      :extra-params="importData"
      @success="fetchData"
    >
      <template #extra-params>
        <a-row :gutter="16">
          <a-col :span="24">
            <a-form-item field="generateAppId" label="是否重新生成appId" required>
              <a-switch v-model="importData.generateAppId" :default-checked="false" type="round" />
            </a-form-item>
          </a-col>
        </a-row>
      </template>
    </ImportModal>
  </div>
</template>

<script lang="ts" setup>
  import jsonConfig from '@/pageconfig/application.json';
  import { FormRecord } from '@/types';
  import { PageParam } from '@/types/global';
  import { deleteById, page, exportJson } from '@/api/application';
  import useLoading from '@/hooks/loading';
  import { Message } from '@arco-design/web-vue';
  import useEventHandle from '@/hooks/eventHandler';
  import { downloadFile } from '@/utils/tools';
  import ApplicationDetail from './module/ApplicationDetail.vue';
  import ApplicationEdit from './module/ApplicationEdit.vue';

  defineComponent({ ApplicationEdit, ApplicationDetail });
  const tableScroll = {
    y: (window.innerHeight * (100 - 55)) / 100,
  };
  const { loading, setLoading } = useLoading(true);
  const editFormTitle = ref('新建角色');
  const editFormVisible = ref(false);
  const editParam = ref({});
  const detailFormVisible = ref(false);
  const importVisible = ref(false);

  const createApplicationParam = ref({});
  const queryParam = ref({});
  const pageParam = ref<PageParam>({ current: 1, size: 10 });
  const queryFormConfig = jsonConfig.queryForm as unknown as FormRecord;
  const { tableConfig } = jsonConfig;
  const tableData = ref<any[]>([]);
  const pageTotal = ref<number>(0);
  const importData = ref<any>({
    generateAppId: false,
  });

  const fetchData = async () => {
    setLoading(true);
    const pageData = await page(pageParam.value, queryParam.value);
    setLoading(false);
    tableData.value = pageData.records;
    pageTotal.value = Number.parseInt(pageData.total, 10);
  };
  fetchData();

  const addData = () => {
    editFormTitle.value = '新建自建应用';
    editFormVisible.value = true;
  };

  const deleteData = async (row: any) => {
    const data = await deleteById({ id: row.id });
    if (data) {
      Message.success('删除成功');
      await fetchData();
    } else {
      Message.error({
        content: '删除失败',
        duration: 2 * 1000,
      });
    }
  };

  const editData = (row: any) => {
    editParam.value = { ...row };
    detailFormVisible.value = true;
  };

  const search = () => {
    fetchData();
  };

  const closeModal = () => {
    if (editFormVisible.value) {
      editFormVisible.value = false;
    }
    if (detailFormVisible.value) {
      detailFormVisible.value = false;
    }
    if (importVisible.value) {
      importVisible.value = false;
    }
    editParam.value = {};
  };

  const updatePageParam = (value: any) => {
    pageParam.value = value;
    fetchData();
  };

  const uploadData = () => {
    importVisible.value = true;
  };

  const exportData = () => {
    exportJson(queryParam.value).then((response) => {
      downloadFile(response);
    });
  };

  const handleEvent = useEventHandle({
    add: addData,
    delete: deleteData,
    edit: editData,
    search,
    close: closeModal,
    upload: uploadData,
    export: exportData,
  });
</script>

<style scoped lang="less">
  :deep(.arco-table-th) {
    &:last-child {
      .arco-table-th-item-title {
        margin-left: 16px;
      }
    }
  }
</style>
