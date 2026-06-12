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
    <!-- 使用最新的 EditModal API -->
    <EditModal v-model:visible="editFormVisible" :title="editFormTitle" :data="editParam" :config="editFormConfig" @event="handleEvent" />
    <ApiDetail :data="detailParam" :visible="detailFormVisible" @event="handleEvent" />
    <ImportModal v-model:visible="importVisible" title="导入接口配置" action="/api/admin/api/import" @success="fetchData" />
  </div>
</template>

<script setup lang="ts">
  import { onMounted } from 'vue';
  import useLoading from '@/hooks/loading';
  import jsonConfig from '@/pageconfig/api.json';
  import { FormRecord } from '@/types';
  import { PageParam } from '@/types/global';
  import { page, deleteById, exportJson } from '@/api/api';
  import { Message } from '@arco-design/web-vue';
  import useEventHandle from '@/hooks/eventHandler';
  import { downloadFile } from '@/utils/tools';
  import generateApiInitFormModel from '@/types/ApiFormModel';
  import ApiDetail from './module/ApiDetail.vue';
  // 导入模块配置处理器
  import { resolveDependencies } from './module/data-handlers';
  import dataConfig from './module/data-config.json';

  const tableScroll = {
    y: (window.innerHeight * (100 - 55)) / 100,
  };
  const { loading, setLoading } = useLoading(true);
  const editFormTitle = ref('新建接口');
  const editFormVisible = ref(false);
  const detailFormVisible = ref(false);
  const importVisible = ref(false);
  const editParam = ref(generateApiInitFormModel());
  const detailParam = ref(generateApiInitFormModel());
  const queryParam = ref({});
  const pageParam = ref<PageParam>({ current: 1, size: 10 });
  const queryFormConfig = jsonConfig.queryForm as unknown as FormRecord;
  const { tableConfig } = jsonConfig;

  const editFormConfig = ref();
  onMounted(() => {
    editFormConfig.value = resolveDependencies(dataConfig as any);
  });

  const tableData = ref<any[]>([]);
  const pageTotal = ref<number>(0);

  const fetchData = async () => {
    setLoading(true);
    const pageData = await page(pageParam.value, queryParam.value);
    setLoading(false);
    tableData.value = pageData.records;
    pageTotal.value = Number.parseInt(pageData.total, 10);
  };
  fetchData();

  const addData = () => {
    editFormTitle.value = '新建接口';
    editFormVisible.value = true;
    editParam.value = generateApiInitFormModel();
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
    detailFormVisible.value = true;
    detailParam.value = row;
  };

  const uploadData = () => {
    importVisible.value = true;
  };

  const exportData = () => {
    exportJson(queryParam.value).then((response) => {
      downloadFile(response);
    });
  };

  const search = () => {
    fetchData();
  };

  const closeModal = (data: any) => {
    editFormVisible.value = data;
    detailFormVisible.value = data;
    importVisible.value = data;
    editParam.value = generateApiInitFormModel();
    detailParam.value = generateApiInitFormModel();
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

  const updatePageParam = (value: any) => {
    pageParam.value = value;
    fetchData();
  };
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
