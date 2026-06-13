<template>
  <div>
    <a-card :bordered="false">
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
      <MappingRuleTemplateDetailModal v-model:visible="detailVisible" :data="detailData" />
      <MappingRuleTemplateEditModal
        v-model:visible="editFormVisible"
        :title="editFormTitle"
        :data="editParam"
        @save="handleSaveTemplate"
      />
    </a-card>
  </div>
</template>

<script setup lang="ts">
  import { Message } from '@arco-design/web-vue';
  import { ref } from 'vue';
  import {
    MappingRuleTemplateQuery,
    MappingRuleTemplateVO,
    page,
    save,
    update,
    updateStatus,
  } from '@/api/mapping-rule-template';
  import jsonConfig from '@/pageconfig/mapping-rule-template.json';
  import useEventHandle from '@/hooks/eventHandler';
  import useLoading from '@/hooks/loading';
  import { FormRecord, TableRecord } from '@/types';
  import { PageParam } from '@/types/global';
  import { getRuleTypeName, getStatusName } from '../mapping-rule-management/utils';
  import MappingRuleTemplateDetailModal from './module/MappingRuleTemplateDetailModal.vue';
  import MappingRuleTemplateEditModal from './module/MappingRuleTemplateEditModal.vue';

  const { loading, setLoading } = useLoading(true);
  const queryParam = ref<MappingRuleTemplateQuery>({});
  const pageParam = ref<PageParam>({ current: 1, size: 10 });
  const pageTotal = ref(0);
  const tableData = ref<Array<MappingRuleTemplateVO & { ruleTypeName: string; statusName: string }>>([]);
  const detailVisible = ref(false);
  const detailData = ref<MappingRuleTemplateVO>();
  const editFormVisible = ref(false);
  const editFormTitle = ref('新建规则模板');
  const editParam = ref<Partial<MappingRuleTemplateVO>>({});

  const queryFormConfig = jsonConfig.queryForm as unknown as FormRecord;
  const { tableConfig } = jsonConfig as unknown as { tableConfig: TableRecord };
  const tableScroll = {
    y: (window.innerHeight * (100 - 58)) / 100,
  };

  function normalizeRecord(record: MappingRuleTemplateVO) {
    return {
      ...record,
      ruleTypeName: getRuleTypeName(record.ruleType),
      statusName: getStatusName(record.status),
    };
  }

  function normalizeQueryParam() {
    const { status, ...rest } = queryParam.value;
    const normalizedParam: MappingRuleTemplateQuery = { ...rest };
    const rawStatus = status as unknown;

    if (rawStatus === '1') {
      normalizedParam.status = true;
    } else if (rawStatus === '0') {
      normalizedParam.status = false;
    } else if (typeof rawStatus === 'boolean') {
      normalizedParam.status = rawStatus;
    }

    return normalizedParam;
  }

  async function fetchData() {
    setLoading(true);
    const pageData = await page(pageParam.value, normalizeQueryParam());
    setLoading(false);
    tableData.value = (pageData.records || []).map(normalizeRecord);
    pageTotal.value = Number.parseInt(`${pageData.total || 0}`, 10);
  }

  function search() {
    pageParam.value.current = 1;
    fetchData();
  }

  function updatePageParam(value: PageParam) {
    pageParam.value = value;
    fetchData();
  }

  function addData() {
    editFormTitle.value = '新建规则模板';
    editParam.value = {
      ruleType: 'COMPOSE',
      sort: 0,
      status: true,
    };
    editFormVisible.value = true;
  }

  function editData(row: MappingRuleTemplateVO) {
    editFormTitle.value = '修改规则模板';
    editParam.value = { ...row };
    editFormVisible.value = true;
  }

  function detail(row: MappingRuleTemplateVO) {
    detailData.value = row;
    detailVisible.value = true;
  }

  async function toggleStatus(row: MappingRuleTemplateVO) {
    if (!row.id) {
      Message.warning('模板ID不能为空');
      return;
    }
    const nextStatus = !row.status;
    const data = await updateStatus({ id: row.id, status: nextStatus });
    if (data) {
      Message.success(nextStatus ? '启用成功' : '禁用成功');
      await fetchData();
    } else {
      Message.error(nextStatus ? '启用失败' : '禁用失败');
    }
  }

  async function handleSaveTemplate(payload: MappingRuleTemplateVO) {
    const data = payload.id ? await update(payload) : await save(payload);
    if (data) {
      Message.success('保存成功');
      editFormVisible.value = false;
      editParam.value = {};
      await fetchData();
    } else {
      Message.error('保存失败');
    }
  }

  const handleEvent = useEventHandle({
    add: addData,
    edit: editData,
    detail,
    toggleStatus,
    search,
  });

  fetchData();
</script>

<style scoped lang="less">
</style>
