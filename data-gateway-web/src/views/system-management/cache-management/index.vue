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
  </div>
</template>

<script setup lang="ts">
  import useLoading from '@/hooks/loading';
  import jsonConfig from '@/pageconfig/cache.json';
  import { FormRecord } from '@/types';
  import { page, deleteById, flushDb } from '@/api/cache';
  import { Message } from '@arco-design/web-vue';
  import useEventHandle from '@/hooks/eventHandler';
  import { PageParam } from '@/types/global';

  const tableScroll = {
    y: (window.innerHeight * (100 - 55)) / 100,
  };
  const { loading, setLoading } = useLoading(true);
  const editFormTitle = ref('新建缓存');
  const editFormVisible = ref(false);
  const editParam = ref({});
  const queryParam = ref({});
  const pageParam = ref<PageParam>({ current: 1, size: 10 });
  const queryFormConfig = jsonConfig.queryForm as unknown as FormRecord;
  const { tableConfig } = jsonConfig;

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
    editFormTitle.value = '新建缓存';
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
  const flushDbData = async () => {
    const data = await flushDb();
    if (data) {
      Message.success('清空成功');
      await fetchData();
    } else {
      Message.error({
        content: '清空失败',
        duration: 2 * 1000,
      });
    }
  };
  const editData = (row: any) => {
    editFormTitle.value = '修改缓存';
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
    flushDb: flushDbData,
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
