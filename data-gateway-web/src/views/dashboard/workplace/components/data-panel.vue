<template>
  <a-col :span="24" class="panel">
    <a-row>
      <a-col class="panel-col" :span="6">
        <a-space>
          <a-avatar :size="54" class="col-avatar">
            <SvgIcon name="workspace-model" :width="60" :height="60" />
          </a-avatar>
          <a-statistic title="模型数量" :value="countData.apiModelCount" :value-from="0" animation>
            <template #suffix>
              <span class="unit">{{ translate('workplace.pecs') }}</span>
            </template>
          </a-statistic>
        </a-space>
      </a-col>
      <a-col class="panel-col" :span="6">
        <a-space>
          <a-avatar :size="54" class="col-avatar">
            <SvgIcon name="workspace-application" :width="40" :height="40" />
          </a-avatar>
          <a-statistic title="应用数量" :value="countData.appCount" :value-from="0" animation show-group-separator>
            <template #suffix>
              <span class="unit">{{ translate('workplace.pecs') }}</span>
            </template>
          </a-statistic>
        </a-space>
      </a-col>
      <a-col class="panel-col" :span="6">
        <a-space>
          <a-avatar :size="54" class="col-avatar">
            <SvgIcon name="workspace-api" :width="60" :height="60" />
          </a-avatar>
          <a-statistic title="接口数量" :value="countData.apiCount" :value-from="0" animation show-group-separator>
            <template #suffix>
              <span class="unit">个接口</span>
            </template>
          </a-statistic>
        </a-space>
      </a-col>
      <a-col class="panel-col" :span="6">
        <a-space>
          <a-avatar :size="54" class="col-avatar">
            <SvgIcon name="workspace-task" :width="60" :height="60" />
          </a-avatar>
          <a-statistic title="任务数量" :value="countData.taskCount" :value-from="0" animation show-group-separator>
            <template #suffix>
              <span class="unit">{{ translate('workplace.pecs') }}</span>
            </template>
          </a-statistic>
        </a-space>
      </a-col>
    </a-row>
    <a-divider class="panel-border" />
  </a-col>
</template>

<script setup lang="ts">
  import { translate } from '@/locale';

  interface Props {
    value?: Record<string, any>;
  }

  const props = withDefaults(defineProps<Props>(), {
    value: () => ({}),
  });

  const countData = ref();
  const initCountData = (data: any) => {
    countData.value = {
      apiModelCount: Number(data.apiModelCount),
      appCount: Number(data.appCount),
      apiCount: Number(data.apiCount),
      taskCount: Number(data.taskCount),
    };
  };
  watchEffect(() => {
    initCountData(props.value);
  });
</script>

<style lang="less" scoped>
  .arco-col.panel {
    margin-bottom: 0;
    padding: 16px 20px 0 20px;
    height: 110px;
  }
  .panel-col {
    padding-left: 43px;
    border-right: 1px solid rgb(var(--gray-2));
    &:first-child {
      padding-left: 0;
    }
    &:last-child {
      border-right: none;
    }
  }
  .col-avatar {
    margin-right: 12px;
    background-color: var(--color-fill-2);
  }
  .up-icon {
    color: rgb(var(--red-6));
  }
  .unit {
    margin-left: 8px;
    color: rgb(var(--gray-8));
    font-size: 12px;
  }
</style>
