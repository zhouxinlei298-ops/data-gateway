<template>
  <a-modal
    :visible="visible"
    width="760px"
    title="规则模板详情"
    title-align="start"
    unmount-on-close
    :footer="false"
    @cancel="emit('update:visible', false)"
  >
    <a-descriptions :column="2" bordered size="medium">
      <a-descriptions-item label="模板编码">{{ data?.templateCode }}</a-descriptions-item>
      <a-descriptions-item label="模板名称">{{ data?.templateName }}</a-descriptions-item>
      <a-descriptions-item label="规则类型">{{ getRuleTypeName(data?.ruleType) }}</a-descriptions-item>
      <a-descriptions-item label="状态">{{ getStatusName(data?.status) }}</a-descriptions-item>
      <a-descriptions-item label="排序">{{ data?.sort }}</a-descriptions-item>
      <a-descriptions-item label="备注">{{ data?.remark || '-' }}</a-descriptions-item>
    </a-descriptions>

    <a-typography-title :heading="6" class="section-title">规则配置</a-typography-title>
    <a-textarea :model-value="formatJson(data?.ruleConfig)" readonly :auto-size="{ minRows: 6, maxRows: 10 }" />

    <a-typography-title :heading="6" class="section-title">模板参数</a-typography-title>
    <a-textarea :model-value="formatJson(data?.templateParams)" readonly :auto-size="{ minRows: 6, maxRows: 10 }" />
  </a-modal>
</template>

<script setup lang="ts">
  import { MappingRuleTemplateVO } from '@/api/mapping-rule-template';
  import { formatJson, getRuleTypeName, getStatusName } from '@/views/system-management/mapping-rule-management/utils';

  defineProps<{
    visible: boolean;
    data?: MappingRuleTemplateVO;
  }>();

  const emit = defineEmits<{
    (event: 'update:visible', value: boolean): void;
  }>();
</script>

<style scoped lang="less">
  .section-title {
    margin-top: 20px;
    margin-bottom: 8px;
  }
</style>
