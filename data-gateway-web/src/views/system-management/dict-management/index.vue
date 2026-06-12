<template>
  <a-row :gutter="12" justify="start">
    <a-col :span="9">
      <a-card :header-style="headerStyle" :body-style="bodyStyle" title="字典类别">
        <QueryForm v-model="categoryQueryForm" :config="categoryQueryFormConfig" @event="handleCategoryEvent" />
        <EditModal
          v-model:visible="editCategoryFormVisible"
          :title="editCategoryFormTitle"
          :data="editCategoryParam"
          :config="editCategoryFormConfig"
          @event="handleCategoryEvent"
        />
        <a-empty v-if="treeData.length === 0" />
        <a-tree
          v-else
          :data="treeData"
          :field-names="{
            key: 'id',
            title: 'name',
          }"
          :selected-keys="[currentDictCategory.id]"
          show-line
          block-node
          class="general-card-tree"
          @select="onTreeSelect"
        >
          <template #switcher-icon>
            <CIcon type="iconfont" icon="icon-dictionary" :size="16" />
          </template>
          <template #title="nodeData">
            <div>
              <span>
                {{ nodeData.name }}
              </span>
              <span style="position: absolute; right: 115px; font-size: 13px; color: #999999">
                {{ nodeData.code }}
              </span>
            </div>
          </template>
          <template #extra="nodeData">
            <a-space>
              <a-link
                style="position: absolute; right: 60px; font-size: 13px"
                type="primary"
                size="small"
                @click="editCategoryData(nodeData)"
              >
                <template #icon>
                  <icon-edit />
                </template>
                编辑
              </a-link>
              <a-link
                style="position: absolute; right: 5px; font-size: 13px"
                size="small"
                status="danger"
                @click="deleteCategoryData(nodeData)"
              >
                <template #icon>
                  <icon-delete />
                </template>
                删除
              </a-link>
            </a-space>
          </template>
        </a-tree>
      </a-card>
    </a-col>
    <a-col :span="15">
      <a-card :header-style="headerStyle" :body-style="bodyStyle" title="字典项">
        <template #extra>
          <a-tag v-if="currentDictCategory.id" color="arcoblue" bordered>{{ currentDictCategory.name }}</a-tag>
        </template>
        <QueryForm v-model="dictQueryParam" :config="queryFormConfig" @event="handleEvent" />
        <PTable :scrollbar="true" :scroll="tableScroll" :data="tableData" :loading="loading" :config="tableConfig" @event="handleEvent" />
        <EditModal
          v-model:visible="editFormVisible"
          :title="editFormTitle"
          :data="editParam"
          :config="editFormConfig"
          @event="handleEvent"
        />
      </a-card>
    </a-col>
  </a-row>
</template>

<script setup lang="ts">
  import { ref, computed, onMounted, onUnmounted } from 'vue';
  import { dictCategoryList, deleteCategory, listByDataType, deleteDict } from '@/api/dict';
  import jsonConfig from '@/pageconfig/dict.json';
  import categoryJsonConfig from '@/pageconfig/dict-category.json';
  import useLoading from '@/hooks/loading';
  import { FormRecord, TableRecord } from '@/types';
  import { Message } from '@arco-design/web-vue';
  import useEventHandle from '@/hooks/eventHandler';

  const { loading, setLoading } = useLoading(true);
  const headerStyle = ref({
    height: '60px',
    border: 0,
  });

  const windowHeight = ref(window.innerHeight);

  const handleResize = () => {
    windowHeight.value = window.innerHeight;
  };

  onMounted(() => {
    window.addEventListener('resize', handleResize);
  });

  onUnmounted(() => {
    window.removeEventListener('resize', handleResize);
  });

  const bodyStyle = computed(() => ({
    padding: '0 20px 20px 20px',
    overflowY: 'auto' as const,
    height: `${windowHeight.value * 0.6}px`,
  }));

  // 字典类别
  const categoryQueryForm = ref({});
  const treeData = ref<any[]>([]);
  const currentDictCategory = ref({
    id: '',
    name: '',
    dataType: '',
  });
  const categoryQueryFormConfig = categoryJsonConfig.queryForm as unknown as FormRecord;
  const editCategoryFormConfig = categoryJsonConfig.editForm as unknown as FormRecord;
  const editCategoryParam = ref({});
  const editCategoryFormVisible = ref(false);
  const editCategoryFormTitle = ref('新建字典类别');
  const addCategoryData = () => {
    editCategoryFormVisible.value = true;
    editCategoryFormTitle.value = '新建字典类别';
    editCategoryParam.value = {};
  };
  const deleteCategoryData = async (row: any) => {
    const data = await deleteCategory({ id: row.id });
    if (data) {
      Message.success('删除成功');
      // eslint-disable-next-line no-use-before-define
      await getDictCategoryList();
    } else {
      Message.error({
        content: '删除失败',
        duration: 2 * 1000,
      });
    }
  };
  const editCategoryData = (row: any) => {
    editCategoryFormVisible.value = true;
    editCategoryFormTitle.value = '修改字典类别';
    editCategoryParam.value = row;
  };
  const searchCategory = () => {
    // eslint-disable-next-line no-use-before-define
    getDictCategoryList();
  };
  const closeCategoryModal = () => {
    if (editCategoryFormVisible.value) {
      editCategoryFormVisible.value = false;
    }
    editCategoryParam.value = {};
  };
  const categoryMethods = {
    addCategoryData,
    deleteCategoryData,
    editCategoryData,
    searchCategory,
    closeCategoryModal,
  };

  const handleCategoryEvent = (method: string, data: any) => {
    if (method === 'add') {
      categoryMethods.addCategoryData();
    } else if (method === 'delete') {
      categoryMethods.deleteCategoryData(data);
    } else if (method === 'edit') {
      categoryMethods.editCategoryData(data);
    } else if (method === 'search') {
      categoryMethods.searchCategory();
    } else if (method === 'close') {
      categoryMethods.closeCategoryModal();
    }
  };

  // 字典项
  const editFormVisible = ref(false);
  const editFormTitle = ref('新建字典项');
  const editParam = ref({});
  const dictQueryParam = ref({});
  const tableScroll = {
    y: (window.innerHeight * (100 - 62)) / 100,
  };
  const queryFormConfig = jsonConfig.queryForm as unknown as FormRecord;
  const editFormConfig = jsonConfig.editForm as unknown as FormRecord;
  const { tableConfig } = jsonConfig as unknown as { tableConfig: TableRecord };
  const tableData = ref<any[]>([]);
  const getDictList = async () => {
    setLoading(true);
    const listData = await listByDataType({
      dataType: currentDictCategory.value.dataType,
    });
    setLoading(false);
    tableData.value = listData;
  };

  const getDictCategoryList = async () => {
    const categoryData = await dictCategoryList({
      ...categoryQueryForm.value,
    });
    treeData.value = categoryData;
    if (categoryData.length > 0) {
      currentDictCategory.value = {
        id: treeData.value[0].id,
        name: treeData.value[0].name,
        dataType: treeData.value[0].code,
      };
    }
    await getDictList();
  };
  getDictCategoryList();

  const onTreeSelect = (newSelectedKeys: Array<string | number>, event: any) => {
    currentDictCategory.value = {
      id: event.node?.id,
      name: event.node?.name,
      dataType: event.node?.code,
    };
    getDictList();
  };

  const addData = () => {
    editFormVisible.value = true;
    editFormTitle.value = `新建字典项【${currentDictCategory.value.name}】`;
    editParam.value = {
      dataType: currentDictCategory.value.dataType,
    };
  };
  const deleteData = async (row: any) => {
    const data = await deleteDict({ id: row.id });
    if (data) {
      Message.success('删除成功');
      await getDictList();
    } else {
      Message.error({
        content: '删除失败',
        duration: 2 * 1000,
      });
    }
  };
  const editData = (row: any) => {
    editFormTitle.value = `修改字典项【${currentDictCategory.value.name}】`;
    editParam.value = { ...row };
    editFormVisible.value = true;
  };
  const search = () => {
    getDictList();
  };
  const closeModal = () => {
    if (editFormVisible.value) {
      editFormVisible.value = false;
    }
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

<style lang="less">
  .general-card-tree {
    padding-top: 5px;
    height: calc(100vh - 43vh);
    overflow-y: auto;
  }
  .arco-tree-node-selected {
    background: rgb(var(--arcoblue-1));
  }
  .arco-tree-node {
    &:hover {
      background: rgb(var(--arcoblue-1));
    }
  }
  .arco-tree-node-title {
    &:hover {
      background: rgb(var(--arcoblue-1));
    }
  }
</style>
