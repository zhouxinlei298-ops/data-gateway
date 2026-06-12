<template>
  <div class="mapping-rule-template-page">
    <a-card :bordered="false">
      <QueryForm v-model="queryParam" :config="queryFormConfig" @event="handleEvent" />
      <PTable
        :scrollbar="true"
        :scroll="tableScroll"
        :data="tableData"
        :loading="loading"
        :config="tableConfig"
        @event="handleEvent"
      />
      <MappingRuleTemplateDetailDrawer v-model:visible="detailVisible" :data="detailData" />
    </a-card>
  </div>
</template>

<script setup lang="ts">
  import { Message } from '@arco-design/web-vue';
  import { ref } from 'vue';
  import {
    getById,
    list,
    MappingRuleTemplateQuery,
    MappingRuleTemplateVO,
    updateStatus,
  } from '@/api/mapping-rule-template';
  import jsonConfig from '@/pageconfig/mapping-rule-template.json';
  import useEventHandle from '@/hooks/eventHandler';
  import useLoading from '@/hooks/loading';
  import { FormRecord, TableRecord } from '@/types';
  import { getRuleTypeName, getStatusName } from '../mapping-rule-management/utils';
  import MappingRuleTemplateDetailDrawer from './module/MappingRuleTemplateDetailDrawer.vue';

  const { loading, setLoading } = useLoading(true);
  const queryParam = ref<MappingRuleTemplateQuery>({});
  const tableData = ref<Array<MappingRuleTemplateVO & { ruleTypeName: string; statusName: string }>>([]);
  const detailVisible = ref(false);
  const detailData = ref<MappingRuleTemplateVO>();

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
    const data = await list(normalizeQueryParam());
    setLoading(false);
    tableData.value = (data || []).map(normalizeRecord);
  }

  async function detail(row: MappingRuleTemplateVO) {
    detailData.value = await getById({ id: row.id });
    detailVisible.value = true;
  }

  async function toggleStatus(row: MappingRuleTemplateVO) {
    const nextStatus = !row.status;
    const data = await updateStatus({ id: row.id, status: nextStatus });
    if (data) {
      Message.success(nextStatus ? '启用成功' : '禁用成功');
      await fetchData();
    } else {
      Message.error(nextStatus ? '启用失败' : '禁用失败');
    }
  }

  function search() {
    fetchData();
  }

  const handleEvent = useEventHandle({
    detail,
    toggleStatus,
    search,
  });

  fetchData();
</script>

<style scoped lang="less">
  .mapping-rule-template-page {
    padding: 16px;
  }
</style>
