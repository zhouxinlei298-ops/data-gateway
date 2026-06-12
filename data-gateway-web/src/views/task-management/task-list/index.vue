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
    >
      <template #applicationTracer="{ record }">
        <a-space>
          <a-tooltip :content="record.sourceAppName" position="tl">
            <a-tag color="arcoblue" size="small">{{ record.sourceAppName }}</a-tag>
          </a-tooltip>
          <icon-arrow-right />
          <a-tooltip :content="record.targetAppName" position="tl">
            <a-tag color="arcoblue" size="small">{{ record.targetAppName }}</a-tag>
          </a-tooltip>
        </a-space>
      </template>
      <template #requestTransform="{ record }">
        <a-tag :color="record.requestTransform === true ? 'arcoblue' : ''" size="small">{{ record.requestTransformName }}</a-tag>
      </template>
      <template #requestShouldReEncrypt="{ record }">
        <a-tag :color="record.requestShouldReEncrypt === true ? 'arcoblue' : ''" size="small">
          {{ record.requestShouldReEncryptName }}
        </a-tag>
      </template>
      <template #responseShouldReEncrypt="{ record }">
        <a-tag :color="record.responseShouldReEncrypt === true ? 'arcoblue' : ''" size="small">
          {{ record.responseShouldReEncryptName }}
        </a-tag>
      </template>
      <template #responseTransform="{ record }">
        <a-tag :color="record.responseTransform === true ? 'arcoblue' : ''" size="small">
          {{ record.responseTransformName }}
        </a-tag>
      </template>
    </PTable>
    <TaskEdit :title="editFormTitle" :data="editParam" :visible="editFormVisible" @event="handleEvent" />
    <ImportModal v-model:visible="importVisible" title="导入任务" action="/api/admin/transform-task/import" @success="fetchData" />
  </div>
</template>

<script lang="ts" setup>
  import useLoading from '@/hooks/loading';
  import jsonConfig from '@/pageconfig/task.json';
  import { FormRecord } from '@/types';
  import { PageParam } from '@/types/global';
  import { page, deleteById, exportJson } from '@/api/task';
  import { Message } from '@arco-design/web-vue';
  import useEventHandle from '@/hooks/eventHandler';
  import { downloadFile } from '@/utils/tools';
  import TaskEdit from './module/TaskEdit.vue';

  const tableScroll = {
    y: (window.innerHeight * (100 - 55)) / 100,
  };
  const { loading, setLoading } = useLoading(true);
  const editFormTitle = ref('新建任务');
  const editFormVisible = ref(false);
  const importVisible = ref(false);
  const editParam = ref();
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

  const addData = () => {
    editFormTitle.value = '新建任务';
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
    editFormTitle.value = '修改任务';
    editParam.value = { ...row };
    editFormVisible.value = true;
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
    importVisible.value = data;
    editParam.value = {};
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
