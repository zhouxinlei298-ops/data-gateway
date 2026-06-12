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
    <TaskInstanceEdit :title="editFormTitle" :data="editParam" :visible="editFormVisible" @event="handleEvent" />
    <TaskInstanceExecutor :title="editFormTitle" :data="editParam" :visible="executeFormVisible" @event="handleEvent" />
    <TaskInstanceLog :data="editParam" :visible="logFormVisible" @event="handleEvent" />
  </div>
</template>

<script setup lang="ts">
  import { onMounted } from 'vue';
  import useLoading from '@/hooks/loading';
  import jsonConfig from '@/pageconfig/task-instance.json';
  import { FormRecord } from '@/types';
  import { PageParam } from '@/types/global';
  import { page, deleteById } from '@/api/task-instance';
  import { Message } from '@arco-design/web-vue';
  import useEventHandle from '@/hooks/eventHandler';
  import dayjs from 'dayjs';
  import TaskInstanceEdit from './module/TaskInstanceEdit.vue';
  import TaskInstanceExecutor from './module/TaskInstanceExecutor.vue';
  import TaskInstanceLog from './module/TaskInstanceLog.vue';
  // 导入模块配置处理器
  import { resolveDependencies } from './module/data-handlers';
  import dataConfig from './module/data-config.json';

  const tableScroll = {
    y: (window.innerHeight * (100 - 62)) / 100,
  };
  const { loading, setLoading } = useLoading(true);

  const editFormTitle = ref('新建任务');
  const editFormVisible = ref(false);
  const executeFormVisible = ref(false);
  const logFormVisible = ref(false);
  const editParam = ref();
  const queryParam = ref({
    id: null,
    monthRange: [dayjs().subtract(1, 'day').format('YYYY-MM-DD'), dayjs().format('YYYY-MM-DD')],
    taskId: null,
    sourceDecryptData: null,
    requestUrl: null,
    status: null,
  });
  const pageParam = ref<PageParam>({ current: 1, size: 10 });
  const queryFormConfig = jsonConfig.queryForm as unknown as FormRecord;
  const clearFormConfig = ref();
  onMounted(() => {
    clearFormConfig.value = resolveDependencies(dataConfig as any);
  });
  const { tableConfig } = jsonConfig;
  const tableData = ref<any[]>([]);
  const pageTotal = ref<number>(0);
  const fetchData = async () => {
    setLoading(true);
    try {
      const pageData = await page(pageParam.value, queryParam.value);
      tableData.value = pageData.records;
      pageTotal.value = Number.parseInt(pageData.total, 10);
    } catch (error) {
      console.error(error);
    } finally {
      setLoading(false);
    }
  };
  fetchData();
  const addData = () => {
    editFormTitle.value = '新建任务实例';
    editFormVisible.value = true;
  };
  const deleteData = async (row: any) => {
    const data = await deleteById({ id: row.id, month: row.month });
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
    editFormTitle.value = '修改任务实例';
    editParam.value = { ...row };
    editFormVisible.value = true;
  };
  const executeData = (row: any) => {
    editFormTitle.value = '执行任务实例';
    editParam.value = { ...row };
    executeFormVisible.value = true;
  };
  const logData = (row: any) => {
    editParam.value = { ...row };
    logFormVisible.value = true;
  };
  const search = () => {
    fetchData();
  };
  const closeModal = (data: any) => {
    editFormVisible.value = data;
    executeFormVisible.value = data;
    logFormVisible.value = data;
    editParam.value = {};
  };
  const handleEvent = useEventHandle({
    add: addData,
    delete: deleteData,
    edit: editData,
    executeData,
    logData,
    search,
    close: closeModal,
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
