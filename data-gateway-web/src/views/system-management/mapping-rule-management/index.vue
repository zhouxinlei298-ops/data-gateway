<template>
  <div class="mapping-rule-page">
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
      <MappingRuleEditModal v-model:visible="editFormVisible" :title="editFormTitle" :data="editParam" @save="handleSaveRule" />
    </a-card>
  </div>
</template>

<script setup lang="ts">
  import { Message } from '@arco-design/web-vue';
  import { ref } from 'vue';
  import { deleteById, MappingRulePayload, MappingRuleQuery, MappingRuleVO, page, save, update } from '@/api/mapping-rule';
  import jsonConfig from '@/pageconfig/mapping-rule.json';
  import useEventHandle from '@/hooks/eventHandler';
  import useLoading from '@/hooks/loading';
  import { FormRecord, TableRecord } from '@/types';
  import { PageParam } from '@/types/global';
  import { BUILTIN_RULE_CODES, getRuleTypeName, getStatusName } from './utils';
  import MappingRuleEditModal from './module/MappingRuleEditModal.vue';

  const { loading, setLoading } = useLoading(true);
  const queryParam = ref<MappingRuleQuery>({});
  const pageParam = ref<PageParam>({ current: 1, size: 10 });
  const pageTotal = ref(0);
  const tableData = ref<Array<MappingRuleVO & { ruleTypeName: string; statusName: string }>>([]);
  const editFormVisible = ref(false);
  const editFormTitle = ref('新建映射规则');
  const editParam = ref<Partial<MappingRulePayload>>({});

  const queryFormConfig = jsonConfig.queryForm as unknown as FormRecord;
  const { tableConfig } = jsonConfig as unknown as { tableConfig: TableRecord };
  const tableScroll = {
    y: (window.innerHeight * (100 - 58)) / 100,
  };

  function normalizeRecord(record: MappingRuleVO) {
    return {
      ...record,
      ruleTypeName: getRuleTypeName(record.ruleType),
      statusName: getStatusName(record.status),
    };
  }

  function normalizeQueryParam() {
    const { status, ...rest } = queryParam.value;
    const normalizedParam: MappingRuleQuery = { ...rest };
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

  function addData() {
    editFormTitle.value = '新建映射规则';
    editParam.value = {
      ruleType: 'COMPOSE',
      status: true,
    };
    editFormVisible.value = true;
  }

  function editData(row: MappingRuleVO) {
    editFormTitle.value = '修改映射规则';
    editParam.value = { ...row };
    editFormVisible.value = true;
  }

  async function deleteData(row: MappingRuleVO) {
    if (BUILTIN_RULE_CODES.includes(row.ruleCode)) {
      Message.warning('内置规则不建议删除，请改为禁用');
      return;
    }

    const data = await deleteById({ id: row.id });
    if (data) {
      Message.success('删除成功');
      await fetchData();
    } else {
      Message.error('删除失败');
    }
  }

  async function handleSaveRule(payload: MappingRulePayload) {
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

  function search() {
    pageParam.value.current = 1;
    fetchData();
  }

  function updatePageParam(value: PageParam) {
    pageParam.value = value;
    fetchData();
  }

  const handleEvent = useEventHandle({
    add: addData,
    edit: editData,
    delete: deleteData,
    search,
  });

  fetchData();
</script>

<style scoped lang="less">
  .mapping-rule-page {
    padding: 16px;
  }
</style>
