<template>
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
  <EditModal v-model:visible="editFormVisible" :title="editFormTitle" :data="editParam" :config="editFormConfig" @event="handleEvent" />
</template>

<script lang="ts" setup>
  import { PageParam } from '@/types/global';
  import jsonConfig from '@/pageconfig/api-request-header.json';
  import { FormRecord } from '@/types';
  import { deleteById, page } from '@/api/api-request-header';
  import useLoading from '@/hooks/loading';
  import { Message } from '@arco-design/web-vue';
  import useEventHandle from '@/hooks/eventHandler';

  const generateFormModel = () => {
    return {
      id: null,
      apiId: null,
      headerKey: null,
      headerName: null,
      headerValue: null,
      valueType: `${1}`,
      generatorExpr: null,
      required: true,
      description: null,
      version: '1.0',
      status: true,
    };
  };

  const props = defineProps({
    visible: {
      type: Boolean,
      required: true,
      default: () => false,
    },
    data: {
      type: Object,
      required: false,
      default: () => {
        return {};
      },
    },
  });

  const tableScroll = {
    y: (window.innerHeight * (100 - 60)) / 100,
  };

  const { loading, setLoading } = useLoading(true);
  const apiData = ref<any>(generateFormModel());
  const queryParam = ref({
    apiId: apiData.value.id,
  });
  const editFormTitle = ref('新建请求Header');
  const editFormVisible = ref(false);
  const editParam = ref<any>(generateFormModel());
  const pageParam = ref<PageParam>({ current: 1, size: 10 });
  const queryFormConfig = jsonConfig.queryForm as unknown as FormRecord;
  const editFormConfig = jsonConfig.editForm as unknown as FormRecord;
  const { tableConfig } = jsonConfig;
  const tableData = ref<any[]>([]);
  const pageTotal = ref<number>(0);
  const fetchData = async () => {
    setLoading(true);
    queryParam.value.apiId = apiData.value.id;
    const pageData = await page(pageParam.value, queryParam.value);
    setLoading(false);
    tableData.value = pageData.records;
    pageTotal.value = Number.parseInt(pageData.total, 10);
  };
  const loadData = (data: any) => {
    apiData.value = data;
  };
  const addData = () => {
    editFormTitle.value = '新建请求Header';
    editParam.value = {
      apiId: apiData.value.id,
      apiName: apiData.value.apiName,
      valueType: `${1}`,
      version: '1.0',
    };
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
    editFormTitle.value = '修改请求Header';
    editParam.value = {
      id: row.id,
      apiId: apiData.value.id,
      apiName: apiData.value.apiName,
    };
    editFormVisible.value = true;
  };
  const search = () => {
    fetchData();
  };
  const closeModal = (data: any) => {
    editFormVisible.value = data;
    editParam.value = {};
  };
  const updatePageParam = (value: any) => {
    pageParam.value = value;
    fetchData();
  };
  const handleEvent = useEventHandle({
    add: addData,
    delete: deleteData,
    edit: editData,
    search,
    close: closeModal,
  });
  watch(
    () => props.data,
    (newVal) => {
      if (newVal) {
        loadData(newVal);
      }
    },
    {
      immediate: true,
    },
  );
  const resetForm = () => {
    queryParam.value = { apiId: '' };
    tableData.value = [];
    pageTotal.value = 0;
    editParam.value = {};
    editFormVisible.value = false;
    pageParam.value = { current: 1, size: 10 };
  };

  defineExpose({
    resetForm,
  });

  watch(
    () => props.visible,
    (newVal) => {
      if (newVal) {
        fetchData();
      }
    },
    {
      immediate: true,
    },
  );
</script>
