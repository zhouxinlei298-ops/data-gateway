<template>
  <div>
    <a-row :gutter="16">
      <a-col :span="6">
        <ChainItem :title="translate('multiDAnalysis.card.title.retentionTrends')" quota="retentionTrends" chart-type="line" />
      </a-col>
      <a-col :span="6">
        <ChainItem :title="translate('multiDAnalysis.card.title.userRetention')" quota="userRetention" chart-type="bar" />
      </a-col>
      <a-col :span="6">
        <ChainItem
          :title="translate('multiDAnalysis.card.title.contentConsumptionTrends')"
          quota="contentConsumptionTrends"
          chart-type="line"
        />
      </a-col>
      <a-col :span="6">
        <ChainItem :title="translate('multiDAnalysis.card.title.contentConsumption')" quota="contentConsumption" chart-type="bar" />
      </a-col>
    </a-row>
  </div>
</template>

<script setup lang="ts">
  import ChainItem from '@/views/visualization/data-analysis/components/chain-item.vue';
  import { translate } from '@/locale';
</script>
