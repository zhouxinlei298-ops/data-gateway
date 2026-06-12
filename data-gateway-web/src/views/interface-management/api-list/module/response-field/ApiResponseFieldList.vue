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
  <FieldEdit field-type="response" :data="editParam" :title="editFormTitle" :visible="editFormVisible" @event="handleEvent" />
</template>

<script lang="ts" setup>
  import { PageParam } from '@/types/global';
  import jsonConfig from '@/pageconfig/api-response-field.json';
  import { FormRecord } from '@/types';
  import { deleteById, page } from '@/api/api-response-field';
  import useLoading from '@/hooks/loading';
  import { Message } from '@arco-design/web-vue';
  import useEventHandle from '@/hooks/eventHandler';
  import generateApiInitFormModel from '@/types/ApiFormModel';
  import FieldEdit from '../FieldEdit.vue';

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
  const apiData = ref<any>(generateApiInitFormModel());
  const queryParam = ref({
    apiId: apiData.value.id,
  });
  const editFormTitle = ref('新建响应字段');
  const editFormVisible = ref(false);
  const editParam = ref({});
  const pageParam = ref<PageParam>({ current: 1, size: 10 });
  const queryFormConfig = jsonConfig.queryForm as unknown as FormRecord;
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
    editFormTitle.value = '新建响应字段';
    editParam.value = {
      apiId: apiData.value.id,
      apiName: apiData.value.apiName,
      modelCode: apiData.value.modelCode,
      modelType: apiData.value.appType,
      modelDataId: null,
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
    editFormTitle.value = '修改响应字段';
    editParam.value = {
      id: row.id,
      apiId: apiData.value.id,
      apiName: apiData.value.apiName,
      modelCode: apiData.value.modelCode,
      modelType: apiData.value.appType,
      modelDataId: null,
    };
    editFormVisible.value = true;
  };
  const search = () => {
    fetchData();
  };
  const closeModal = (data: any) => {
    editFormVisible.value = data;
    editParam.value = {};
    fetchData();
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
