<template>
  <div>
    <QueryForm v-model="queryParam" :config="queryFormConfig" @event="handleEvent" />
    <PTable
      :scrollbar="true"
      :scroll="tableScroll"
      :data="tableData"
      pagination
      :total="pageTotal"
      :page-param="pageParam"
      :loading="loading"
      :config="tableConfig"
      @update:page="updatePageParam"
      @event="handleEvent"
    />
    <!-- 使用最新的 EditModal API -->
    <EditModal v-model:visible="editFormVisible" :title="editFormTitle" :data="editParam" :config="editFormConfig" @event="handleEvent" />
  </div>
</template>

<script setup lang="ts">
  import { onMounted } from 'vue';
  import useLoading from '@/hooks/loading';
  import jsonConfig from '@/pageconfig/ip-access-rule.json';
  import { FormRecord } from '@/types';
  import { page, deleteById } from '@/api/ip-access-rule';
  import { Message } from '@arco-design/web-vue';
  import useEventHandle from '@/hooks/eventHandler';
  import { PageParam } from '@/types/global';
  // 导入模块配置处理器
  import { resolveDependencies } from './module/data-handlers';
  import dataConfig from './module/data-config.json';

  const tableScroll = {
    y: (window.innerHeight * (100 - 55)) / 100,
  };
  const { loading, setLoading } = useLoading(true);
  const editFormTitle = ref('新建IP访问规则');
  const editFormVisible = ref(false);
  const editParam = ref({});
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
  const updatePageParam = (value: any) => {
    pageParam.value = value;
    fetchData();
  };
  const addData = () => {
    editFormTitle.value = '新建IP访问规则';
    editFormVisible.value = true;
    editParam.value = {};
  };
  const deleteData = async (row: any) => {
    const data = await deleteById({ key: row.key });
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
    editFormTitle.value = '修改IP访问规则';
    editParam.value = { ...row };
    editFormVisible.value = true;
  };
  const search = () => {
    fetchData();
  };
  const closeModal = () => {
    editFormVisible.value = false;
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
  :deep(.arco-table-th) {
    &:last-child {
      .arco-table-th-item-title {
        margin-left: 16px;
      }
    }
  }
</style>
